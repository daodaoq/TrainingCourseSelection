package cn.xuetu.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("course_resource")
public class CourseResource {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long courseId;
    public Long classId;
    public Long lessonId;
    public Long uploadedBy;
    public String title;
    public String description;
    public String category;
    public String originalName;
    public String mediaType;
    public String objectKey;
    public Long sizeBytes;
    public String sha256;
    public String state;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
    public LocalDateTime publishedAt;
}
