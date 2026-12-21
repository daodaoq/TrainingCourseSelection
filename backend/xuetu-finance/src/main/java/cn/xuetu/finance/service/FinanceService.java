package cn.xuetu.finance.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.finance.dto.DailyFinance;
import cn.xuetu.finance.dto.FinanceSummary;
import cn.xuetu.finance.dto.TransactionView;
import java.time.LocalDate;
import java.util.List;

public interface FinanceService {
    FinanceSummary summary(Long studentId);

    PageResult<TransactionView> transactions(
            Long studentId,
            String type,
            String keyword,
            LocalDate from,
            LocalDate to,
            PageQuery page);

    List<DailyFinance> daily(LocalDate from, LocalDate to);

    byte[] csv(LocalDate from, LocalDate to, String type);
}
