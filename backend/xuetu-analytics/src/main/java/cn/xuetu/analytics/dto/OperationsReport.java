package cn.xuetu.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OperationsReport(
        LocalDate from,
        LocalDate to,
        Summary summary,
        List<Day> trend,
        List<CourseMetric> courses,
        List<ClassMetric> classes,
        List<StatusMetric> approvals,
        List<StatusMetric> warnings) {
    public record Summary(
            long orders,
            long paid,
            long refunded,
            long learners,
            BigDecimal payments,
            BigDecimal refunds,
            BigDecimal netRevenue,
            double conversion,
            long openWarnings,
            long pendingApprovals) {}

    public record Day(
            LocalDate date,
            long orders,
            long paidOrders,
            BigDecimal payments,
            BigDecimal refunds) {}

    public record CourseMetric(
            long courseId,
            String title,
            long orders,
            long paid,
            long refunded,
            BigDecimal netRevenue) {}

    public record ClassMetric(
            long classId,
            String className,
            String courseTitle,
            int capacity,
            int taken,
            LocalDate startDate) {}

    public record StatusMetric(String name, long count) {}
}
