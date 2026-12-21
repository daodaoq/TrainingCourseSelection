package cn.xuetu.messaging.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("message_outbox")
public class OutboxEvent {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String route;
    public Long aggregateId;
    public String status;
    public Integer attempts;
    public LocalDateTime nextAttemptAt;
    public String lastError;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
