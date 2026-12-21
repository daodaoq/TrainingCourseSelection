package cn.xuetu.knowledge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("knowledge_document")
public class KnowledgeDocument {
    public static final String PENDING = "PENDING";
    public static final String READY = "READY";
    public static final String DELETING = "DELETING";

    @TableId(type = IdType.AUTO)
    public Long id;

    public Long ownerId;
    public String title;
    public String source;
    public String body;
    public LocalDateTime createdAt;
    public String indexState;
}
