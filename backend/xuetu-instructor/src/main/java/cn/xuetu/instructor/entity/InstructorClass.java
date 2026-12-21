package cn.xuetu.instructor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("instructor_class")
public class InstructorClass {
    @TableId(type = IdType.INPUT)
    public Long classId;

    public Long instructorId;
    public LocalDateTime assignedAt;
}
