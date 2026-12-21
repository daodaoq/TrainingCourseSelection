package cn.xuetu.enrollment.dto;

import cn.xuetu.common.dto.PageResult;
import java.math.BigDecimal;

public record OrderCenterView(
        long totalOrders,
        long pendingOrders,
        long paidOrders,
        long closedOrders,
        BigDecimal paidAmount,
        PageResult<OrderView> orders) {}
