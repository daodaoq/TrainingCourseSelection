package cn.xuetu.admin.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CourseInput(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 50) String category,
        @NotBlank @Size(max = 30) String level,
        @NotBlank @Size(max = 255) String summary,
        @NotBlank @Size(max = 8000) String description,
        @NotBlank @Size(max = 255) String audience,
        @NotBlank @Size(max = 8000) String syllabus,
        @NotNull @Min(1) @Max(10000) Integer hours,
        @NotNull @DecimalMin("0.01") @DecimalMax("9999999") BigDecimal price,
        @NotBlank @Size(max = 30) String icon,
        @NotBlank @Size(max = 30) String color) {}
