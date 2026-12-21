package cn.xuetu.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TicketReplyRequest(@NotBlank @Size(max = 5000) String content) {}
