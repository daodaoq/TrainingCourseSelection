package cn.xuetu.assessment.dto;

import java.util.List;

public record QuestionView(
        Long id,
        Long courseId,
        String questionType,
        String prompt,
        List<QuestionOption> options,
        List<String> correct,
        String explanation,
        String difficulty) {}
