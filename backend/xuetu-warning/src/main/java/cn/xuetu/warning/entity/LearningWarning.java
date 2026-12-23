package cn.xuetu.warning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("learning_warning")
public class LearningWarning {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;
    public String studentName;
    public Long recordId;
    public Long classId;
    public String courseTitle;
    public String className;
    public String warningType;
    public Long targetId;
    public String severity;
    public String detail;
    public String status;
    public LocalDateTime firstSeenAt;
    public LocalDateTime lastSeenAt;
    public LocalDateTime resolvedAt;
    public Long handledBy;
    public LocalDateTime handledAt;
    public String followUp;
}
