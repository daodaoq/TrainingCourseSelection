package cn.xuetu.learning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("learning_record")
public class LearningRecord {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long orderId;

    public Long studentId;

    public Long classId;
    public Integer progress;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
