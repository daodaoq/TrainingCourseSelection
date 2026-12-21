package cn.xuetu.common.dto;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        int status,
        String code,
        String message,
        String requestId,
        Instant timestamp,
        Map<String, String> fieldErrors) {}
