package cn.xuetu.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("exam_attempt")
public class ExamAttempt {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long paperId;

    public Long studentId;

    public Long recordId;
    public Integer attemptNo;
    public Integer score;
    public String status;
    public Boolean passed;
    public LocalDateTime startedAt;
    public LocalDateTime deadlineAt;
    public LocalDateTime submittedAt;
}
