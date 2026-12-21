package cn.xuetu.evaluation.dto;

public record ReviewEligibility(
        boolean eligible, String reason, Long recordId, OwnReview existing) {}
