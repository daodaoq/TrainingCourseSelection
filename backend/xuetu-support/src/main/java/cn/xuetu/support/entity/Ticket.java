package cn.xuetu.support.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("service_ticket")
public class Ticket {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;

    public Long orderId;

    public Long assignedTo;
    public String title;
    public String category;
    public String priority;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
