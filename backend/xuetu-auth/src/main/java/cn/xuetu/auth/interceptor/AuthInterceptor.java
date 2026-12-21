package cn.xuetu.auth.interceptor;

import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final AuthService auth;

    public AuthInterceptor(AuthService auth) {
        this.auth = auth;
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
        long accountId = auth.authenticate(token);
        String role = auth.role(accountId);
        request.setAttribute("studentId", accountId);
        request.setAttribute("accountRole", role);

        String path = request.getRequestURI();
        if (path.startsWith("/api/admin/")) {
            requireRole(role, "ADMIN", "仅教务管理员可以访问");
        } else if (path.startsWith("/api/teacher/")) {
            requireRole(role, "TEACHER", "仅授课讲师可以访问");
        } else if (!path.startsWith("/api/auth/") && !path.startsWith("/api/account/")) {
            requireRole(role, "STUDENT", "该业务为学员专用，请使用对应入口");
        }
        return true;
    }

    private void requireRole(String actual, String expected, String message) {
        if (!expected.equals(actual)) throw new ApiException(HttpStatus.FORBIDDEN, message);
    }
}
