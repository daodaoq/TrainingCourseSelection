package cn.xuetu.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActionConfirmationRequest(
        @NotBlank @Size(max = 80) String token, Long conversationId) {}
