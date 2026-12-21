package cn.xuetu.admin.service;

import cn.xuetu.admin.entity.AdminOperationLog;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;

public interface AdminAuditService {
    void record(long actor, String requestId, String method, String path, int status, long millis);

    PageResult<AdminOperationLog> query(String keyword, String method, PageQuery page);
}
