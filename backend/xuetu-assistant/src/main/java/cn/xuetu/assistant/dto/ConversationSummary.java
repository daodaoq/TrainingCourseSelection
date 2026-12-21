package cn.xuetu.assistant.dto;

import java.time.LocalDateTime;

public record ConversationSummary(
        Long id, String title, LocalDateTime createdAt, LocalDateTime updatedAt) {}
