package cn.xuetu.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public record PaperRequest(
        @NotNull @Positive Long classId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 5000) String instructions,
        @NotNull @Min(1) @Max(180) Integer durationMinutes,
        @NotNull @Min(1) Integer passScore,
        @NotNull @Min(1) @Max(10) Integer maxAttempts,
        @NotNull Boolean required,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        @NotEmpty @Size(max = 50) List<@Valid PaperItemRequest> items) {}
