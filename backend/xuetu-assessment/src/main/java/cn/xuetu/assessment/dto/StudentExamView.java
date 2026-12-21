package cn.xuetu.assessment.dto;

import java.time.LocalDateTime;
import java.util.List;

public record StudentExamView(
        Long paperId,
        Long classId,
        String className,
        String courseTitle,
        String title,
        String instructions,
        int durationMinutes,
        int passScore,
        int totalScore,
        int maxAttempts,
        boolean required,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String availability,
        boolean canStart,
        List<ExamAttemptSummary> attempts) {}
