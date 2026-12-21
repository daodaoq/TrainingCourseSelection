package cn.xuetu.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("ai_request_log")
public class AiRequestLog {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long conversationId;

    public Long studentId;

    public Long durationMs;
    public String mode;
    public Integer toolCount;
    public Integer sourceCount;
    public LocalDateTime createdAt;
}
