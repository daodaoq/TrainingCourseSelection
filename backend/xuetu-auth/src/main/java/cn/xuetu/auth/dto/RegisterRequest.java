package cn.xuetu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{3,40}", message = "账号须为 3-40 位字母、数字或下划线")
                String username,
        @NotBlank @Size(max = 60) String displayName,
        @NotBlank @Size(min = 8, max = 100, message = "密码至少需要 8 位") String password,
        @NotBlank @Pattern(regexp = "[0-9+ -]{6,30}") String phone,
        @NotBlank @Email @Size(max = 100) String email) {}
