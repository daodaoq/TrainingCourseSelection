package cn.xuetu.knowledge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("knowledge_import_job")
public class KnowledgeImportJob {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long ownerId;

    public Long documentId;
    public Long fileId;
    public String title;
    public String source;
    public String fileName;
    public String fileType;
    public String extractedText;
    public String status;
    public String errorMessage;
    public Integer textLength;
    public Integer pageCount;
    public Integer attempts;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
