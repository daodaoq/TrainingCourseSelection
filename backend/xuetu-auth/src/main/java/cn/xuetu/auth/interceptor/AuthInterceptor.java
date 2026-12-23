package cn.xuetu.auth.interceptor;

import cn.xuetu.auth.security.RequestRateLimiter;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final AuthService auth;
    private final RequestRateLimiter rateLimiter;

    public AuthInterceptor(AuthService auth, RequestRateLimiter rateLimiter) {
        this.auth = auth;
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = null;
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (AuthService.COOKIE.equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }
        var account = auth.authenticate(token);

        // Use the route already resolved by Spring MVC, not the untrusted raw request URI.
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "无法确认接口访问权限");
        }
        String path = pattern.toString();
        String role = account.role();
        if (isUnder(path, "/api/admin")) {
            requireRole(role, "ADMIN", "仅教务管理员可以访问");
        } else if (isUnder(path, "/api/teacher")) {
            requireRole(role, "TEACHER", "仅授课讲师可以访问");
        } else if (!isUnder(path, "/api/auth") && !isUnder(path, "/api/account")) {
            requireRole(role, "STUDENT", "该业务为学员专用，请使用对应入口");
        }

        if ("POST".equals(request.getMethod())) {
            checkExpensiveRequest(path, account.id());
        }
        request.setAttribute("studentId", account.id());
        request.setAttribute("accountRole", role);
        return true;
    }

    private boolean isUnder(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private void checkExpensiveRequest(String path, long accountId) {
        String subject = Long.toString(accountId);
        if (path.endsWith("/assistant/chat")) {
            rateLimiter.check("ai-chat", subject, 30, Duration.ofMinutes(1));
            rateLimiter.check("ai-chat-day", subject, 300, Duration.ofDays(1));
        } else if (path.equals("/api/knowledge/search")) {
            rateLimiter.check("knowledge-search", subject, 60, Duration.ofMinutes(1));
        } else if (path.endsWith("/knowledge/imports")
                || path.endsWith("/knowledge/documents")
                || path.endsWith("/reindex")) {
            rateLimiter.check("knowledge-write", subject, 10, Duration.ofMinutes(1));
        } else if (path.equals("/api/study-plans")) {
            rateLimiter.check("study-plan-generation", subject, 5, Duration.ofMinutes(1));
        } else if (path.endsWith("/course-resources")) {
            rateLimiter.check("course-resource-upload", subject, 15, Duration.ofMinutes(1));
        } else if (path.contains("/attachments/") || path.endsWith("/attachments/tickets")) {
            rateLimiter.check("business-attachment-upload", subject, 20, Duration.ofMinutes(1));
        } else if (path.equals("/api/account/avatar")) {
            rateLimiter.check("avatar-upload", subject, 10, Duration.ofMinutes(1));
        } else if (path.equals("/api/files") || path.equals("/api/admin/files")) {
            rateLimiter.check("file-upload", subject, 20, Duration.ofMinutes(1));
        }
    }

    private void requireRole(String actual, String expected, String message) {
        if (!expected.equals(actual)) {
            throw new ApiException(HttpStatus.FORBIDDEN, message);
        }
    }
}
