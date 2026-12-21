package cn.xuetu.support.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("course_favorite")
public class Favorite {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;

    public Long courseId;
    public LocalDateTime createdAt;
}
