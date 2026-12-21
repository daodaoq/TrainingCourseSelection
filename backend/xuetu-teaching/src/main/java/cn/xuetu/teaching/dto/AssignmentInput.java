package cn.xuetu.teaching.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record AssignmentInput(
        @NotNull @Positive Long classId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 12000) String instructions,
        @NotNull LocalDateTime deadline,
        @NotNull @Min(1) @Max(1000) Integer maxScore) {}
