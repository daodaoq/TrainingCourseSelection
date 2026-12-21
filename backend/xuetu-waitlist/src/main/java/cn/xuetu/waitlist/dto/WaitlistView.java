package cn.xuetu.waitlist.dto;

import java.time.LocalDateTime;

public record WaitlistView(
        Long id,
        Long classId,
        Long courseId,
        String courseTitle,
        String className,
        String studentName,
        String status,
        int position,
        int remaining,
        LocalDateTime offeredAt,
        LocalDateTime expiresAt,
        Long orderId,
        LocalDateTime createdAt) {}
