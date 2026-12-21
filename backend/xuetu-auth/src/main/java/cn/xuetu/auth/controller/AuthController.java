package cn.xuetu.auth.controller;

import cn.xuetu.auth.dto.LoginRequest;
import cn.xuetu.auth.dto.StudentProfile;
import cn.xuetu.auth.security.RequestRateLimiter;
import cn.xuetu.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final RequestRateLimiter rateLimiter;
    private final boolean secureCookie;

    public AuthController(
            AuthService auth,
            RequestRateLimiter rateLimiter,
            @Value("${app.session-cookie-secure:false}") boolean secureCookie) {
        this.auth = auth;
        this.rateLimiter = rateLimiter;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/login")
    public ResponseEntity<StudentProfile> login(
            @Valid @RequestBody LoginRequest credentials, HttpServletRequest request) {
        rateLimiter.check("login-ip", request.getRemoteAddr(), 120, Duration.ofMinutes(1));
        var login = auth.login(credentials.username(), credentials.password());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(login.token(), Duration.ofDays(7)))
                .body(login.profile());
    }

    @GetMapping("/me")
    public StudentProfile me(@RequestAttribute("studentId") long studentId) {
        return auth.profile(studentId);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Boolean>> logout(
            @CookieValue(name = AuthService.COOKIE, required = false) String token) {
        auth.logout(token);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .body(Map.of("success", true));
    }

    private String cookie(String token, Duration age) {
        return ResponseCookie.from(AuthService.COOKIE, token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(age)
                .build()
                .toString();
    }
}
