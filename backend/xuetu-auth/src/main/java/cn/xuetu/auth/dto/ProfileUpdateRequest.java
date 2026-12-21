package cn.xuetu.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank @Size(max = 60) String displayName,
        @NotBlank @Pattern(regexp = "[0-9+ -]{6,30}") String phone,
        @NotBlank @Email @Size(max = 100) String email,
        @Size(max = 500) String bio,
        @Size(max = 300) String learningGoal) {}
