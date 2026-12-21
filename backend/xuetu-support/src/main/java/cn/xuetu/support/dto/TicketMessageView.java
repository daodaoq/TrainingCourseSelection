package cn.xuetu.support.dto;

import java.time.LocalDateTime;

public record TicketMessageView(
        Long id, String senderName, String senderRole, String content, LocalDateTime createdAt) {}
