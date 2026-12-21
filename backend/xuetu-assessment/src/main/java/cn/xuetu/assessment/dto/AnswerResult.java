package cn.xuetu.assessment.dto;

import java.util.List;

public record AnswerResult(
        Long itemId,
        String prompt,
        List<QuestionOption> options,
        List<String> selected,
        List<String> correctAnswers,
        boolean correct,
        int points,
        int awardedPoints,
        String explanation) {}
