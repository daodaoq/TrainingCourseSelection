package cn.xuetu.planning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;

@TableName("study_plan_item")
public class StudyPlanItem {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long planId;
    public Long courseId;
    public String courseTitle;
    public String courseLevel;
    public Long classId;
    public String className;
    public LocalDate startDate;
    public Integer remainingHours;
    public Integer estimatedWeeks;
    public Integer sequenceNo;
    public String objective;
    public String syllabus;
    public Boolean completed;
}
