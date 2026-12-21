package cn.xuetu.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("exam_answer")
public class ExamAnswer {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long attemptId;

    public Long itemId;
    public String selectedJson;
    public Boolean correct;
    public Integer awardedPoints;
}
