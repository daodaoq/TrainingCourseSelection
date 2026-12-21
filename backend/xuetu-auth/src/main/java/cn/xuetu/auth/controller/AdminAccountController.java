package cn.xuetu.auth.controller;

import cn.xuetu.auth.dto.AccountAdminView;
import cn.xuetu.auth.dto.AccountStatusRequest;
import cn.xuetu.auth.service.StudentAccountService;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/accounts")
public class AdminAccountController {
    private final StudentAccountService accounts;

    public AdminAccountController(StudentAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/page")
    public PageResult<AccountAdminView> accounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return accounts.accounts(keyword, new PageQuery(page, size));
    }

    @PutMapping("/{id}/enabled")
    public AccountAdminView setEnabled(
            @PathVariable long id, @Valid @RequestBody AccountStatusRequest request) {
        return accounts.setEnabled(id, request.enabled());
    }
}
