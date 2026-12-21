package cn.xuetu.learning.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LearningProgressRequest(@NotNull @Min(0) @Max(100) Integer progress) {}
