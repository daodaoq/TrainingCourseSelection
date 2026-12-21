package cn.xuetu.auth.controller;

import cn.xuetu.auth.dto.AccountProfile;
import cn.xuetu.auth.dto.PasswordChangeRequest;
import cn.xuetu.auth.dto.ProfileUpdateRequest;
import cn.xuetu.auth.service.StudentAccountService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private final StudentAccountService accounts;

    public AccountController(StudentAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/profile")
    public AccountProfile profile(@RequestAttribute("studentId") long student) {
        return accounts.profile(student);
    }

    @PutMapping("/profile")
    public AccountProfile update(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody ProfileUpdateRequest request) {
        return accounts.update(student, request);
    }

    @PostMapping("/password")
    public Map<String, Boolean> changePassword(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody PasswordChangeRequest request) {
        accounts.changePassword(student, request);
        return Map.of("success", true);
    }
}
