package cn.xuetu.enrollment.dto;

import cn.xuetu.common.dto.PriceQuote;
import cn.xuetu.enrollment.entity.OrderEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record OrderView(
        Long id,
        String orderNo,
        Long classId,
        Long courseId,
        String courseTitle,
        String icon,
        String color,
        String className,
        String instructor,
        String format,
        String schedule,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal amount,
        PriceQuote pricing,
        String status,
        LocalDateTime createdAt,
        LocalDateTime paidAt,
        LocalDateTime refundedAt,
        boolean canPay,
        boolean canCancel,
        boolean canTransfer,
        boolean canRefund,
        List<OrderEvent> events) {}
