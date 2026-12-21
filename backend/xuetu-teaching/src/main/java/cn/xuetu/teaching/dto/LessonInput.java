package cn.xuetu.teaching.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record LessonInput(
        @NotNull @Positive Long classId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 500) String objective,
        @NotBlank @Size(max = 12000) String content,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        @NotNull @Min(1) @Max(1000) Integer sortOrder) {}
