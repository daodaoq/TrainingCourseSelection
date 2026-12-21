package cn.xuetu.enrollment.dto;

/** Paid learner and current progress for a training class; excludes private authentication data. */
public record ClassRosterEntry(
        Long studentId,
        String displayName,
        String email,
        String phone,
        int progress,
        String learningStatus) {}
