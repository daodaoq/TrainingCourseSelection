package cn.xuetu.assessment.dto;

import java.util.List;

public record AttemptView(
        ExamAttemptSummary attempt,
        String title,
        int totalScore,
        int passScore,
        List<ExamItemView> items,
        List<AnswerResult> results) {}
