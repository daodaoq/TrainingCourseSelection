package cn.xuetu.enrollment.job;

import cn.xuetu.enrollment.service.EnrollmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderMaintenance {
    private static final Logger log = LoggerFactory.getLogger(OrderMaintenance.class);
    private final EnrollmentService enrollment;

    public OrderMaintenance(EnrollmentService enrollment) {
        this.enrollment = enrollment;
    }

    @Scheduled(fixedDelayString = "${app.order-expiry-scan-ms:60000}")
    public void expire() {
        for (var order : enrollment.expiredCandidates()) {
            try {
                enrollment.expire(order.studentId, order.id);
            } catch (Exception e) {
                log.warn("Order expiration failed for {}", order.id, e);
            }
        }
    }
}
