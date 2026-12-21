package cn.xuetu.assistant.dto;

import java.time.LocalDateTime;

public record ConversationMessage(
        Long id, String role, String content, AssistantReply reply, LocalDateTime createdAt) {}
