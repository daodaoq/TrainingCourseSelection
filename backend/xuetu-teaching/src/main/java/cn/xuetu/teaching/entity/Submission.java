package cn.xuetu.teaching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("assignment_submission")
public class Submission {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long assignmentId;

    public Long studentId;

    public Long graderId;
    public String content;
    public String status;
    public String feedback;
    public Integer score;
    public LocalDateTime submittedAt;
    public LocalDateTime gradedAt;
}
