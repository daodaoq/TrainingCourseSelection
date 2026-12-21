package cn.xuetu.teaching.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("teaching_lesson")
public class Lesson {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long classId;
    public String title;
    public String objective;
    public String content;
    public LocalDateTime startAt;
    public LocalDateTime endAt;
    public Integer sortOrder;
}
