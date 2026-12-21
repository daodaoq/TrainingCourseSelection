package cn.xuetu.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("exam_paper")
public class ExamPaper {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long classId;
    public String title;
    public String instructions;
    public String status;
    public Integer durationMinutes;
    public Integer passScore;
    public Integer totalScore;
    public Integer maxAttempts;

    @TableField("is_required")
    public Boolean required;

    public LocalDateTime startAt;

    public LocalDateTime endAt;

    public LocalDateTime createdAt;

    public LocalDateTime updatedAt;
}
