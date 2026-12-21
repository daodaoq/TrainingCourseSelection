package cn.xuetu.assessment.dto;

import java.time.LocalDateTime;

public record ExamAttemptSummary(
        Long id,
        Long paperId,
        int attemptNo,
        String status,
        LocalDateTime startedAt,
        LocalDateTime deadlineAt,
        LocalDateTime submittedAt,
        Integer score,
        Boolean passed) {}
