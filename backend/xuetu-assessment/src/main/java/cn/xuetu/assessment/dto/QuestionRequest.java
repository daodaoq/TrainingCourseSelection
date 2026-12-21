package cn.xuetu.assessment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record QuestionRequest(
        @NotNull @Positive Long courseId,
        @NotBlank String questionType,
        @NotBlank @Size(max = 2000) String prompt,
        @NotEmpty @Size(min = 2, max = 6) List<@Valid QuestionOption> options,
        @NotEmpty List<String> correct,
        @NotBlank @Size(max = 2000) String explanation,
        @NotBlank String difficulty) {}
