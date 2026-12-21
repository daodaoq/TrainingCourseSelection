package cn.xuetu.evaluation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @Positive long recordId,
        @Min(1) @Max(5) int overall,
        @Min(1) @Max(5) int contentRating,
        @Min(1) @Max(5) int instructorRating,
        @Min(1) @Max(5) int serviceRating,
        @NotBlank @Size(min = 5, max = 1500) String comment,
        @NotNull Boolean anonymous) {}
