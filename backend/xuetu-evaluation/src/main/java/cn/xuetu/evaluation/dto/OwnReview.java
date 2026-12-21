package cn.xuetu.evaluation.dto;

import java.time.LocalDateTime;

public record OwnReview(
        Long id,
        Long courseId,
        Long recordId,
        Long classId,
        String courseTitle,
        String className,
        int overall,
        int contentRating,
        int instructorRating,
        int serviceRating,
        String comment,
        boolean anonymous,
        String status,
        String moderationNote,
        String instructorReply,
        LocalDateTime updatedAt) {}
