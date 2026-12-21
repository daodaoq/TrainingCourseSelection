package cn.xuetu.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyFinance(
        LocalDate date, BigDecimal payment, BigDecimal refund, BigDecimal netRevenue) {}
