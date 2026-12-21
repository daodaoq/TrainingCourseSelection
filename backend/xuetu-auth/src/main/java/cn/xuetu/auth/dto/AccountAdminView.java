package cn.xuetu.auth.dto;

import java.time.LocalDateTime;

public record AccountAdminView(
        Long id,
        String username,
        String displayName,
        String email,
        String phone,
        boolean enabled,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt) {}
