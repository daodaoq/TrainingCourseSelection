package cn.xuetu.auth.dto;

import java.time.LocalDateTime;

public record AccountProfile(
        StudentProfile user,
        String bio,
        String learningGoal,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt) {}
