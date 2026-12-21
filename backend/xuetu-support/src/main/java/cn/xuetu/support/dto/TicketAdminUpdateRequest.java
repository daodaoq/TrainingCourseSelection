package cn.xuetu.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TicketAdminUpdateRequest(
        @Size(max = 5000) String content, @NotBlank String status, @NotBlank String priority) {}
