package cn.xuetu.storage.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("stored_file")
public class StoredFile {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long ownerId;
    public String purpose;
    public String originalName;
    public String contentType;
    public String objectKey;
    public Long sizeBytes;
    public String sha256;
    public String state;
    public LocalDateTime createdAt;
}
