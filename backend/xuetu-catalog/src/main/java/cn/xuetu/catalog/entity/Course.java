package cn.xuetu.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;

@TableName("course")
public class Course {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String title;

    public String category;

    public String level;

    public String summary;

    public String description;

    public String audience;

    public String syllabus;

    public String icon;

    public String color;
    public Integer hours;
    public BigDecimal price;
}
