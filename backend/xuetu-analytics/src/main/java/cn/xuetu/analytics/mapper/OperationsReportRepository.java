package cn.xuetu.analytics.mapper;

import cn.xuetu.analytics.dto.OperationsReport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL projections avoid loading operational entities or exposing individual student records. */
@Repository
public class OperationsReportRepository {
    private final JdbcTemplate jdbc;

    public OperationsReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Cohort(long orders, long paid, long refunded, long learners) {}

    public record Ledger(BigDecimal payments, BigDecimal refunds) {}

    public Cohort cohort(LocalDate from, LocalDate exclusive) {
        return jdbc.queryForObject(
                """
                SELECT COUNT(*) AS orders,
                    COUNT(paid_at) AS paid,
                    COUNT(refunded_at) AS refunded,
                    COUNT(DISTINCT student_id) AS learners
                FROM enrollment_order WHERE created_at>=? AND created_at<?
                """,
                (rs, n) ->
                        new Cohort(
                                rs.getLong("orders"),
                                rs.getLong("paid"),
                                rs.getLong("refunded"),
                                rs.getLong("learners")),
                from,
                exclusive);
    }

    public Ledger ledger(LocalDate from, LocalDate exclusive) {
        return jdbc.queryForObject(
                """
                SELECT COALESCE(SUM(CASE WHEN type='PAYMENT' THEN amount ELSE 0 END),0) AS payments,
                       COALESCE(SUM(CASE WHEN type='REFUND' THEN amount ELSE 0 END),0) AS refunds
                FROM payment_transaction WHERE created_at>=? AND created_at<?
                """,
                (rs, n) -> new Ledger(rs.getBigDecimal("payments"), rs.getBigDecimal("refunds")),
                from,
                exclusive);
    }

    public List<OperationsReport.Day> orderDays(LocalDate from, LocalDate exclusive) {
        return jdbc.query(
                """
                SELECT DATE(created_at) AS day,COUNT(*) AS orders,COUNT(paid_at) AS paid
                FROM enrollment_order WHERE created_at>=? AND created_at<? GROUP BY DATE(created_at)
                """,
                (rs, n) ->
                        new OperationsReport.Day(
                                rs.getDate("day").toLocalDate(),
                                rs.getLong("orders"),
                                rs.getLong("paid"),
                                BigDecimal.ZERO,
                                BigDecimal.ZERO),
                from,
                exclusive);
    }

    public List<OperationsReport.Day> cashDays(LocalDate from, LocalDate exclusive) {
        return jdbc.query(
                """
                SELECT DATE(created_at) AS day,
                       SUM(CASE WHEN type='PAYMENT' THEN amount ELSE 0 END) AS payments,
                       SUM(CASE WHEN type='REFUND' THEN amount ELSE 0 END) AS refunds
                FROM payment_transaction WHERE created_at>=? AND created_at<? GROUP BY DATE(created_at)
                """,
                (rs, n) ->
                        new OperationsReport.Day(
                                rs.getDate("day").toLocalDate(),
                                0,
                                0,
                                rs.getBigDecimal("payments"),
                                rs.getBigDecimal("refunds")),
                from,
                exclusive);
    }

    public List<OperationsReport.CourseMetric> courseMetrics(LocalDate from, LocalDate exclusive) {
        return jdbc.query(
                """
                SELECT c.id,c.title,COALESCE(o.orders,0) AS orders,COALESCE(o.paid,0) AS paid,
                       COALESCE(o.refunded,0) AS refunded,COALESCE(p.net,0) AS net
                FROM course c
                LEFT JOIN (
                    SELECT course_id,COUNT(*) AS orders,COUNT(paid_at) AS paid,COUNT(refunded_at) AS refunded
                    FROM enrollment_order WHERE created_at>=? AND created_at<? GROUP BY course_id
                ) o ON o.course_id=c.id
                LEFT JOIN (
                    SELECT e.course_id,SUM(CASE WHEN t.type='PAYMENT' THEN t.amount WHEN t.type='REFUND' THEN -t.amount ELSE 0 END) AS net
                    FROM payment_transaction t JOIN enrollment_order e ON e.id=t.order_id
                    WHERE t.created_at>=? AND t.created_at<? GROUP BY e.course_id
                ) p ON p.course_id=c.id
                WHERE o.orders IS NOT NULL OR p.net IS NOT NULL
                ORDER BY orders DESC,c.id LIMIT 20
                """,
                (rs, n) ->
                        new OperationsReport.CourseMetric(
                                rs.getLong("id"),
                                rs.getString("title"),
                                rs.getLong("orders"),
                                rs.getLong("paid"),
                                rs.getLong("refunded"),
                                rs.getBigDecimal("net")),
                from,
                exclusive,
                from,
                exclusive);
    }

    public List<OperationsReport.ClassMetric> classes() {
        return jdbc.query(
                """
                SELECT t.id,t.name,c.title,t.capacity,t.taken,t.start_date
                FROM training_class t JOIN course c ON c.id=t.course_id
                WHERE t.end_date>=CURRENT_DATE
                ORDER BY t.start_date,t.id LIMIT 50
                """,
                (rs, n) ->
                        new OperationsReport.ClassMetric(
                                rs.getLong("id"),
                                rs.getString("name"),
                                rs.getString("title"),
                                rs.getInt("capacity"),
                                rs.getInt("taken"),
                                rs.getDate("start_date").toLocalDate()));
    }

    public List<OperationsReport.StatusMetric> approvals(LocalDate from, LocalDate exclusive) {
        return jdbc.query(
                """
                SELECT status,COUNT(*) AS total FROM order_change_request
                WHERE created_at>=? AND created_at<? GROUP BY status
                """,
                (rs, n) ->
                        new OperationsReport.StatusMetric(
                                rs.getString("status"), rs.getLong("total")),
                from,
                exclusive);
    }

    public List<OperationsReport.StatusMetric> warnings() {
        return jdbc.query(
                """
                SELECT status,COUNT(*) AS total FROM learning_warning GROUP BY status
                """,
                (rs, n) ->
                        new OperationsReport.StatusMetric(
                                rs.getString("status"), rs.getLong("total")));
    }

    public long openWarnings() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM learning_warning WHERE status<>'RESOLVED'", Long.class);
    }

    public long pendingApprovals() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM order_change_request WHERE status='PENDING'", Long.class);
    }
}
