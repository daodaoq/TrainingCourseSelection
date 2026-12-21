package cn.xuetu.assessment.dto;

import java.util.List;

public record ExamItemView(
        Long id, String questionType, String prompt, List<QuestionOption> options, int points) {}
