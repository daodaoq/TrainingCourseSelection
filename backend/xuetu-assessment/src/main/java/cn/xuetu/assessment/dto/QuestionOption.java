package cn.xuetu.assessment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record QuestionOption(
        @NotBlank @Pattern(regexp = "[A-F]") String key, @NotBlank @Size(max = 500) String text) {}
