package cn.xuetu.auth.controller;

import cn.xuetu.auth.dto.AccountAdminView;
import cn.xuetu.auth.dto.AccountStatusRequest;
import cn.xuetu.auth.service.StudentAccountService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/accounts")
public class AdminAccountController {
    private final StudentAccountService accounts;

    public AdminAccountController(StudentAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    public List<AccountAdminView> accounts() {
        return accounts.accounts();
    }

    @PutMapping("/{id}/enabled")
    public AccountAdminView setEnabled(
            @PathVariable long id, @Valid @RequestBody AccountStatusRequest request) {
        return accounts.setEnabled(id, request.enabled());
    }
}
