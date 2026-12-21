package cn.xuetu.assessment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AnswerInput(
        @NotNull @Positive Long itemId, @NotNull @Size(max = 6) List<String> selected) {}
