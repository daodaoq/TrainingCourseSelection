package cn.xuetu.instructor.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InstructorCreateRequest(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{3,40}") String username,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Size(max = 60) String displayName,
        @NotBlank @Size(max = 100) String specialty,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Pattern(regexp = "[0-9+ -]{6,30}") String phone,
        @Size(max = 1000) String bio) {}
