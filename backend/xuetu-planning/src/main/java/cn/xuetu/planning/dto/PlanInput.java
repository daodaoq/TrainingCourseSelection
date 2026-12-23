package cn.xuetu.planning.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlanInput(
        @NotBlank @Size(max = 500) String goal,
        @NotBlank String level,
        @Min(1) @Max(40) int weeklyHours) {}
