package cn.xuetu.evaluation.dto;

import cn.xuetu.common.dto.PageResult;

public record CourseReviewOverview(
        RatingSummary summary, PageResult<PublicReview> reviews, ReviewEligibility eligibility) {}
