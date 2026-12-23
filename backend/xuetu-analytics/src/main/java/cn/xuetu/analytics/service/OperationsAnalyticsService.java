package cn.xuetu.analytics.service;

import cn.xuetu.analytics.dto.OperationsReport;
import java.time.LocalDate;

public interface OperationsAnalyticsService {
    OperationsReport report(long account, LocalDate from, LocalDate to);
}
