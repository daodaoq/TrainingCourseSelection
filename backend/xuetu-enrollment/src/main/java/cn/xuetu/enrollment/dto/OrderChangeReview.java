package cn.xuetu.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderChangeReview(@NotBlank String decision, @Size(max = 500) String note) {}
