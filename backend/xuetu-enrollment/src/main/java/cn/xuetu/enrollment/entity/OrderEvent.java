package cn.xuetu.enrollment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("order_event")
public class OrderEvent {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long orderId;
    public String eventType;
    public String description;
    public LocalDateTime createdAt;
}
