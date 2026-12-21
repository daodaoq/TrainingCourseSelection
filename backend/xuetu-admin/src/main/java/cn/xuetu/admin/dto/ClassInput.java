package cn.xuetu.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ClassInput(
        @NotNull @Positive Long courseId,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 60) String instructor,
        @NotBlank @Size(max = 100) String location,
        @NotBlank @Size(max = 30) String format,
        @NotBlank @Size(max = 100) String schedule,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @Min(1) @Max(10000) Integer capacity) {}
