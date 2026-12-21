package cn.xuetu.evaluation.application.impl;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.evaluation.application.ReviewFacade;
import cn.xuetu.evaluation.dto.ClassReviewOverview;
import cn.xuetu.evaluation.dto.CourseReviewOverview;
import cn.xuetu.evaluation.service.ReviewService;
import cn.xuetu.instructor.service.InstructorService;
import org.springframework.stereotype.Component;

@Component
public class ReviewFacadeImpl implements ReviewFacade {
    private final ReviewService reviews;
    private final InstructorService instructors;

    public ReviewFacadeImpl(ReviewService reviews, InstructorService instructors) {
        this.reviews = reviews;
        this.instructors = instructors;
    }

    @Override
    public CourseReviewOverview courseOverview(long studentId, long courseId, PageQuery page) {
        return new CourseReviewOverview(
                reviews.summary(courseId),
                reviews.published(courseId, page),
                reviews.eligibility(studentId, courseId));
    }

    @Override
    public ClassReviewOverview classOverview(long instructorId, long classId, PageQuery page) {
        instructors.requireClass(instructorId, classId);
        return new ClassReviewOverview(
                reviews.classSummary(classId), reviews.classReviews(classId, page));
    }
}
