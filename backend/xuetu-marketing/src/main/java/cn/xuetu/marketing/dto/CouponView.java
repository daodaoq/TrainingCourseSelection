package cn.xuetu.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CouponView(
        Long id,
        Long campaignId,
        String title,
        String discountType,
        BigDecimal discountValue,
        BigDecimal minSpend,
        Long courseId,
        String courseTitle,
        String status,
        Long orderId,
        LocalDateTime claimedAt,
        LocalDateTime expiresAt) {}
