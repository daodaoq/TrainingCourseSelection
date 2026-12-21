package cn.xuetu.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;

@TableName("training_class")
public class TrainingClass {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long courseId;
    public String name;
    public String instructor;
    public String location;
    public String format;
    public String schedule;
    public LocalDate startDate;
    public LocalDate endDate;
    public Integer capacity;
    public Integer taken;
}
