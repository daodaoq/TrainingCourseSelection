package cn.xuetu.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConversationTitleRequest(@NotBlank @Size(max = 120) String title) {}
