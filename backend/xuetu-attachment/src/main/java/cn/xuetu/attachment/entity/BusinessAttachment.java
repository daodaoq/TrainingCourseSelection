package cn.xuetu.attachment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("business_attachment")
public class BusinessAttachment {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String businessType;
    public Long targetId;
    public Long parentId;
    public Long uploadedBy;
    public String originalName;
    public Long sizeBytes;
    public String sha256;
    public String objectKey;
    public String state;
    public LocalDateTime createdAt;
}
