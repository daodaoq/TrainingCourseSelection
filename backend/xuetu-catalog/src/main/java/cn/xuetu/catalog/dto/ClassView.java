package cn.xuetu.catalog.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ClassView(
        Long id,
        Long courseId,
        String courseTitle,
        String category,
        String icon,
        String color,
        BigDecimal price,
        String name,
        String instructor,
        String location,
        String format,
        String schedule,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int taken,
        int remaining,
        String status) {}
