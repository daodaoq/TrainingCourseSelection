package cn.xuetu.planning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("study_plan")
public class StudyPlan {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;
    public String goal;
    public String level;
    public Integer weeklyHours;
    public String rationale;
    public String mode;
    public LocalDateTime createdAt;
}
