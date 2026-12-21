package cn.xuetu.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AssistantChatRequest(
        @NotBlank @Size(max = 1500) String message,
        @Size(max = 20) List<ChatTurn> history,
        Long conversationId) {}
