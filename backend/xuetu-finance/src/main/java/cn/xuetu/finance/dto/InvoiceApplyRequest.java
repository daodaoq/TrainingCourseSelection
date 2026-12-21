package cn.xuetu.finance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record InvoiceApplyRequest(
        @NotNull @Positive Long orderId,
        @NotBlank @Size(max = 180) String invoiceTitle,
        @Size(max = 40) String taxNo,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank String titleType) {}
