package cn.xuetu.evaluation.application;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.evaluation.dto.ClassReviewOverview;
import cn.xuetu.evaluation.dto.CourseReviewOverview;

public interface ReviewFacade {
    CourseReviewOverview courseOverview(long studentId, long courseId, PageQuery page);

    ClassReviewOverview classOverview(long instructorId, long classId, PageQuery page);
}
