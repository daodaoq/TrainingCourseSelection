package cn.xuetu.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "请输入账号") @Size(max = 40) String username,
        @NotBlank(message = "请输入密码") @Size(max = 100) String password) {}
