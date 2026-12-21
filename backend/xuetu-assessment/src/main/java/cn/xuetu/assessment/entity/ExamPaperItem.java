package cn.xuetu.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("exam_paper_item")
public class ExamPaperItem {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long paperId;

    public Long questionId;
    public Integer sortOrder;
    public Integer points;
    public String questionType;
    public String prompt;
    public String optionsJson;
    public String answerJson;
    public String explanation;
}
