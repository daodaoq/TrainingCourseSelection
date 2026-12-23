package cn.xuetu.analytics.service.impl;

import cn.xuetu.analytics.dto.OperationsReport;
import cn.xuetu.analytics.mapper.OperationsReportRepository;
import cn.xuetu.analytics.service.OperationsAnalyticsService;
import cn.xuetu.auth.service.AuthService;
import cn.xuetu.common.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationsAnalyticsServiceImpl implements OperationsAnalyticsService {
    private final AuthService auth;
    private final OperationsReportRepository repository;

    public OperationsAnalyticsServiceImpl(AuthService auth, OperationsReportRepository repository) {
        this.auth = auth;
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public OperationsReport report(long account, LocalDate from, LocalDate to) {
        if (!"ADMIN".equals(auth.role(account))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅教务可查看运营数据");
        }
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (end.isBefore(start)
                || ChronoUnit.DAYS.between(start, end) > 365
                || end.isAfter(LocalDate.now())) {
            throw ApiException.bad("请选择有效的统计日期，最长 366 天且不能超过今天");
        }
        LocalDate exclusive = end.plusDays(1);
        var cohort = repository.cohort(start, exclusive);
        var ledger = repository.ledger(start, exclusive);
        var summary =
                new OperationsReport.Summary(
                        cohort.orders(),
                        cohort.paid(),
                        cohort.refunded(),
                        cohort.learners(),
                        ledger.payments(),
                        ledger.refunds(),
                        ledger.payments().subtract(ledger.refunds()),
                        cohort.orders() == 0
                                ? 0
                                : Math.round(1000.0 * cohort.paid() / cohort.orders()) / 10.0,
                        repository.openWarnings(),
                        repository.pendingApprovals());
        Map<LocalDate, OperationsReport.Day> orders = new HashMap<>();
        repository.orderDays(start, exclusive).forEach(day -> orders.put(day.date(), day));
        Map<LocalDate, OperationsReport.Day> cash = new HashMap<>();
        repository.cashDays(start, exclusive).forEach(day -> cash.put(day.date(), day));
        var trend =
                start.datesUntil(exclusive)
                        .map(
                                day -> {
                                    var o = orders.get(day);
                                    var p = cash.get(day);
                                    return new OperationsReport.Day(
                                            day,
                                            o == null ? 0 : o.orders(),
                                            o == null ? 0 : o.paidOrders(),
                                            p == null ? BigDecimal.ZERO : p.payments(),
                                            p == null ? BigDecimal.ZERO : p.refunds());
                                })
                        .toList();
        return new OperationsReport(
                start,
                end,
                summary,
                trend,
                repository.courseMetrics(start, exclusive),
                repository.classes(),
                repository.approvals(start, exclusive),
                repository.warnings());
    }
}
