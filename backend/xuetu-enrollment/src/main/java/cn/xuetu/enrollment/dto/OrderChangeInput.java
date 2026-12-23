package cn.xuetu.enrollment.dto;

import jakarta.validation.constraints.Size;

public record OrderChangeInput(Long classId, @Size(max = 500) String reason) {}
