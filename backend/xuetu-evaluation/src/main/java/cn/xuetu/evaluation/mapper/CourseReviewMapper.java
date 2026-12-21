package cn.xuetu.evaluation.mapper;

import cn.xuetu.evaluation.dto.RatingAggregate;
import cn.xuetu.evaluation.entity.CourseReview;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CourseReviewMapper extends BaseMapper<CourseReview> {
    @Select("SELECT * FROM course_review WHERE id = #{id} FOR UPDATE")
    CourseReview lock(@Param("id") long id);

    @Select(
            """
            <script>
            SELECT COUNT(*) AS review_count,
                   COALESCE(ROUND(AVG(overall), 1), 0) AS overall,
                   COALESCE(ROUND(AVG(content_rating), 1), 0) AS content,
                   COALESCE(ROUND(AVG(instructor_rating), 1), 0) AS instructor,
                   COALESCE(ROUND(AVG(service_rating), 1), 0) AS service,
                   COALESCE(SUM(overall = 1), 0) AS stars1,
                   COALESCE(SUM(overall = 2), 0) AS stars2,
                   COALESCE(SUM(overall = 3), 0) AS stars3,
                   COALESCE(SUM(overall = 4), 0) AS stars4,
                   COALESCE(SUM(overall = 5), 0) AS stars5
              FROM course_review
             WHERE status = 'PUBLISHED'
               <if test="courseId != null">AND course_id = #{courseId}</if>
               <if test="classId != null">AND class_id = #{classId}</if>
            </script>
            """)
    RatingAggregate aggregate(@Param("courseId") Long courseId, @Param("classId") Long classId);
}
