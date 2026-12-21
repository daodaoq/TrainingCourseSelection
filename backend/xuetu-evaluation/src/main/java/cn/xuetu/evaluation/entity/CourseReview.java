package cn.xuetu.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("course_review")
public class CourseReview {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;
    public Long courseId;
    public Long classId;
    public Long recordId;
    public Integer overall;
    public Integer contentRating;
    public Integer instructorRating;
    public Integer serviceRating;
    public String comment;
    public Boolean anonymous;
    public String status;
    public String moderationNote;
    public Long moderatorId;
    public LocalDateTime moderatedAt;
    public String instructorReply;
    public String replyInstructorName;
    public LocalDateTime repliedAt;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
