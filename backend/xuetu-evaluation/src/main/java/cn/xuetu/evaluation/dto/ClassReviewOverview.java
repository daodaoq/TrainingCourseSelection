package cn.xuetu.evaluation.dto;

import cn.xuetu.common.dto.PageResult;

public record ClassReviewOverview(RatingSummary summary, PageResult<PublicReview> reviews) {}
