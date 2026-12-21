package cn.xuetu.evaluation.dto;

import java.time.LocalDateTime;

/** Public and instructor-facing response. Never contains student ids or moderation information. */
public record PublicReview(
        Long id,
        String author,
        int overall,
        int contentRating,
        int instructorRating,
        int serviceRating,
        String comment,
        String instructorReply,
        String replyInstructorName,
        LocalDateTime repliedAt,
        LocalDateTime updatedAt) {}
