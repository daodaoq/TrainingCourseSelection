package cn.xuetu.admin.service.impl;

import cn.xuetu.admin.entity.AdminOperationLog;
import cn.xuetu.admin.mapper.AdminOperationLogMapper;
import cn.xuetu.admin.service.AdminAuditService;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class AdminAuditServiceImpl implements AdminAuditService {
    private final AdminOperationLogMapper mapper;
    private final AuthService auth;

    public AdminAuditServiceImpl(AdminOperationLogMapper mapper, AuthService auth) {
        this.mapper = mapper;
        this.auth = auth;
    }

    @Override
    public void record(
            long actor, String requestId, String method, String path, int status, long millis) {
        var entry = new AdminOperationLog();
        entry.actorId = actor;
        entry.actorName = auth.profile(actor).displayName();
        entry.requestId = requestId;
        entry.method = method;
        entry.targetPath = path.substring(0, Math.min(path.length(), 255));
        entry.httpStatus = status;
        entry.durationMs = millis;
        entry.createdAt = LocalDateTime.now();
        mapper.insert(entry);
    }

    @Override
    public PageResult<AdminOperationLog> query(String keyword, String method, PageQuery page) {
        var filter = new QueryWrapper<AdminOperationLog>();
        if (keyword != null && !keyword.isBlank()) {
            filter.and(
                    q ->
                            q.like("target_path", keyword)
                                    .or()
                                    .like("actor_name", keyword)
                                    .or()
                                    .like("request_id", keyword));
        }
        if (method != null && !method.isBlank()) {
            filter.eq("method", method);
        }
        long total = mapper.selectCount(filter);
        if (page.offset() >= total) {
            return PageResult.of(java.util.List.of(), total, page);
        }
        var entries =
                mapper.selectList(
                        filter.orderByDesc("created_at", "id")
                                .last("LIMIT " + page.offset() + "," + page.size()));
        return PageResult.of(entries, total, page);
    }
}
