package cn.xuetu.admin.controller;

import cn.xuetu.admin.entity.AdminOperationLog;
import cn.xuetu.admin.service.AdminAuditService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {
    private final AdminAuditService audit;

    public AdminAuditController(AdminAuditService audit) {
        this.audit = audit;
    }

    @GetMapping
    public PageResult<AdminOperationLog> query(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String method,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return audit.query(keyword, method, new PageQuery(page, size));
    }
}
