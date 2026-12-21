package cn.xuetu.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("ai_message")
public class ChatMessage {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long conversationId;
    public String role;
    public String content;
    public String replyJson;
    public LocalDateTime createdAt;
}
