package cn.xuetu.finance.dto;

import java.math.BigDecimal;

public record FinanceTotals(
        BigDecimal payment, BigDecimal refund, long paymentCount, long refundCount) {}
