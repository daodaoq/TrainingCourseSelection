package cn.xuetu.admin.dto;

import java.math.BigDecimal;

public record OrderTotals(long totalOrders, long pendingOrders, BigDecimal paidRevenue) {}
