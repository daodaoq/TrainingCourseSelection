package cn.xuetu.knowledge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("knowledge_search_log")
public class SearchLog {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;

    public Long durationMs;
    public String queryText;
    public String embeddingMode;
    public Integer hitCount;
    public Boolean success;
    public LocalDateTime createdAt;
}
