package cn.xuetu.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TicketCreateRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank String category,
        @NotBlank @Size(max = 5000) String content,
        Long orderId) {}
