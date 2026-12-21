package cn.xuetu.support.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TicketView(
        Long id,
        Long studentId,
        String studentName,
        String title,
        String category,
        String priority,
        String status,
        Long orderId,
        String assignee,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<TicketMessageView> messages) {}
