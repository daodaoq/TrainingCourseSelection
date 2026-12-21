package cn.xuetu.auth.controller;

import cn.xuetu.auth.dto.RegisterRequest;
import cn.xuetu.auth.dto.StudentProfile;
import cn.xuetu.auth.security.RequestRateLimiter;
import cn.xuetu.auth.service.StudentAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {
    private final StudentAccountService accounts;
    private final RequestRateLimiter rateLimiter;

    public RegistrationController(StudentAccountService accounts, RequestRateLimiter rateLimiter) {
        this.accounts = accounts;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/register")
    public ResponseEntity<StudentProfile> register(
            @Valid @RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        rateLimiter.check("register-ip", servletRequest.getRemoteAddr(), 30, Duration.ofMinutes(1));
        return ResponseEntity.status(HttpStatus.CREATED).body(accounts.register(request));
    }
}
