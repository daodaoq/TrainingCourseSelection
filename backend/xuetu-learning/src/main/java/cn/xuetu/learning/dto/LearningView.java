package cn.xuetu.learning.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LearningView(
        Long id,
        Long orderId,
        Long classId,
        Long courseId,
        String courseTitle,
        String icon,
        String color,
        String className,
        String instructor,
        LocalDate startDate,
        LocalDate endDate,
        int progress,
        String status,
        LocalDateTime updatedAt) {}
