package cn.xuetu.assistant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("ai_tool_log")
public class AiToolLog {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long requestId;

    public Long durationMs;
    public String toolName;
    public Boolean success;
    public LocalDateTime createdAt;
}
