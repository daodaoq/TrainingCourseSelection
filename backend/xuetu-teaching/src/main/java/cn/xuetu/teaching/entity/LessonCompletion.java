package cn.xuetu.teaching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("lesson_completion")
public class LessonCompletion {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long lessonId;

    public Long studentId;
    public LocalDateTime completedAt;
}
