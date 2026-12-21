package cn.xuetu.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("exam_question")
public class ExamQuestion {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long courseId;
    public String questionType;
    public String prompt;
    public String optionsJson;
    public String answerJson;
    public String explanation;
    public String difficulty;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
