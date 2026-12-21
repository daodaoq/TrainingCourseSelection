package cn.xuetu.marketing.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CampaignRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 500) String description,
        @NotBlank String discountType,
        @NotNull @DecimalMin("0.01") @DecimalMax("999999") BigDecimal discountValue,
        @NotNull @DecimalMin("0") BigDecimal minSpend,
        Long courseId,
        @NotNull @Min(1) @Max(100000) Integer totalStock,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt) {}
