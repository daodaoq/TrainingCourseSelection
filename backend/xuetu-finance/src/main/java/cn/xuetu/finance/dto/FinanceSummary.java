package cn.xuetu.finance.dto;

import java.math.BigDecimal;

public record FinanceSummary(
        BigDecimal totalPayment,
        BigDecimal totalRefund,
        BigDecimal netRevenue,
        long paymentCount,
        long refundCount,
        long pendingInvoices,
        long issuedInvoices) {}
