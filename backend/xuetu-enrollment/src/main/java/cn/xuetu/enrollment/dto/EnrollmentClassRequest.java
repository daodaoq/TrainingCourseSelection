package cn.xuetu.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollmentClassRequest(@NotNull @Positive Long classId, @Positive Long couponId) {}
