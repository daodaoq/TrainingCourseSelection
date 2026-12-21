package cn.xuetu.instructor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("instructor_profile")
public class Instructor {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long accountId;
    public String displayName;
    public String specialty;
    public String bio;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
