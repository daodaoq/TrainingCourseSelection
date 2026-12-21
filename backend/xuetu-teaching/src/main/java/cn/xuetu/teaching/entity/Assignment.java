package cn.xuetu.teaching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("teaching_assignment")
public class Assignment {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long classId;
    public String title;
    public String instructions;
    public LocalDateTime deadline;
    public LocalDateTime createdAt;
    public Integer maxScore;
}
