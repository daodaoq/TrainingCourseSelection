package cn.xuetu.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InvoiceReviewRequest(@NotBlank String decision, @Size(max = 500) String note) {}
