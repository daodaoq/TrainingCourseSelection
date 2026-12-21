package cn.xuetu.auth.dto;

public record StudentProfile(
        Long id, String username, String displayName, String phone, String email, String role) {}
