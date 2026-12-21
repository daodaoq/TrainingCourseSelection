package cn.xuetu.search.dto;

import java.time.LocalDateTime;

public record OrderActivity(
        Long id,
        Long orderId,
        String orderNo,
        Long studentId,
        String eventType,
        String description,
        LocalDateTime createdAt) {}
