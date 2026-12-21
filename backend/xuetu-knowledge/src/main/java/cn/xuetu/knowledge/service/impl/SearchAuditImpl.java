package cn.xuetu.knowledge.service.impl;

import cn.xuetu.knowledge.dto.KnowledgeSearchMetrics;
import cn.xuetu.knowledge.entity.SearchLog;
import cn.xuetu.knowledge.mapper.SearchLogMapper;
import cn.xuetu.knowledge.service.SearchAudit;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class SearchAuditImpl implements SearchAudit {
    private final SearchLogMapper logs;

    public SearchAuditImpl(SearchLogMapper logs) {
        this.logs = logs;
    }

    @Override
    public void record(
            long student, String query, String mode, int hits, long ms, boolean success) {
        try {
            SearchLog l = new SearchLog();
            l.studentId = student;
            l.queryText = query.substring(0, Math.min(query.length(), 1000));
            l.embeddingMode = mode;
            l.hitCount = hits;
            l.durationMs = ms;
            l.success = success;
            l.createdAt = LocalDateTime.now();
            logs.insert(l);
        } catch (Exception ignored) {
        }
    }

    @Override
    public KnowledgeSearchMetrics summary() {
        var list =
                logs.selectList(
                        new QueryWrapper<SearchLog>()
                                .ge("created_at", LocalDateTime.now().minusDays(7)));
        return new KnowledgeSearchMetrics(
                list.size(),
                list.stream().filter(l -> Boolean.TRUE.equals(l.success)).count(),
                list.stream().mapToLong(l -> l.hitCount).sum(),
                (long) list.stream().mapToLong(l -> l.durationMs).average().orElse(0),
                list.stream()
                        .reduce((a, b) -> a.createdAt.isAfter(b.createdAt) ? a : b)
                        .map(l -> l.embeddingMode)
                        .orElse("暂无记录"));
    }
}
