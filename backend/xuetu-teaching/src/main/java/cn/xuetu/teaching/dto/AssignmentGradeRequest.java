package cn.xuetu.teaching.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignmentGradeRequest(
        @NotNull @Min(0) Integer score, @NotBlank @Size(max = 2000) String feedback) {}
