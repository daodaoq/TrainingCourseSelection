package cn.xuetu.admin.config;

import cn.xuetu.admin.service.AdminAuditService;
import cn.xuetu.common.filter.RequestTraceFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AdminAuditConfig implements WebMvcConfigurer {
    private static final Logger log = LoggerFactory.getLogger(AdminAuditConfig.class);
    private static final String STARTED = "adminAuditStarted";
    private static final Set<String> WRITES = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final AdminAuditService audit;

    public AdminAuditConfig(AdminAuditService audit) {
        this.audit = audit;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(
                        new HandlerInterceptor() {
                            @Override
                            public boolean preHandle(
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    Object handler) {
                                if (WRITES.contains(request.getMethod())) {
                                    request.setAttribute(STARTED, System.nanoTime());
                                }
                                return true;
                            }

                            @Override
                            public void afterCompletion(
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    Object handler,
                                    Exception error) {
                                Object started = request.getAttribute(STARTED);
                                Object actor = request.getAttribute("studentId");
                                if (!(started instanceof Long start)
                                        || !(actor instanceof Long student)) {
                                    return;
                                }
                                try {
                                    audit.record(
                                            student,
                                            MDC.get(RequestTraceFilter.MDC_KEY),
                                            request.getMethod(),
                                            request.getRequestURI(),
                                            response.getStatus(),
                                            (System.nanoTime() - start) / 1_000_000);
                                } catch (Exception exception) {
                                    log.warn("Admin operation audit recording failed", exception);
                                }
                            }
                        })
                .addPathPatterns("/api/admin/**")
                .order(20);
    }
}
