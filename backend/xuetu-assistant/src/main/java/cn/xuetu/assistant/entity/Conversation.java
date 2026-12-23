package cn.xuetu.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("ai_conversation")
public class Conversation {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;
    public String roleScope;
    public String title;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
