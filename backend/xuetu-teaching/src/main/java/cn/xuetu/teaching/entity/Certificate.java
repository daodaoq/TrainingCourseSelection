package cn.xuetu.teaching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("learning_certificate")
public class Certificate {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long recordId;

    public Long studentId;

    public Long courseId;
    public String code;
    public String studentName;
    public String courseTitle;
    public Integer hours;
    public LocalDateTime issuedAt;
}
