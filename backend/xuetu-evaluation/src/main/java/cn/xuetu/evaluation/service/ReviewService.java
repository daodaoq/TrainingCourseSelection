package cn.xuetu.evaluation.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.evaluation.dto.AdminReview;
import cn.xuetu.evaluation.dto.OwnReview;
import cn.xuetu.evaluation.dto.PublicReview;
import cn.xuetu.evaluation.dto.RatingSummary;
import cn.xuetu.evaluation.dto.ReviewEligibility;
import cn.xuetu.evaluation.dto.ReviewModerationRequest;
import cn.xuetu.evaluation.dto.ReviewRequest;
import java.util.List;

public interface ReviewService {
    RatingSummary summary(long courseId);

    RatingSummary classSummary(long classId);

    PageResult<PublicReview> published(long courseId, PageQuery page);

    PageResult<PublicReview> classReviews(long classId, PageQuery page);

    ReviewEligibility eligibility(long studentId, long courseId);

    List<OwnReview> mine(long studentId);

    OwnReview submit(long studentId, long courseId, ReviewRequest request);

    PageResult<AdminReview> adminList(String status, Long courseId, String keyword, PageQuery page);

    AdminReview moderate(long adminId, long reviewId, ReviewModerationRequest request);

    PublicReview reply(long instructorAccountId, long classId, long reviewId, String content);
}
