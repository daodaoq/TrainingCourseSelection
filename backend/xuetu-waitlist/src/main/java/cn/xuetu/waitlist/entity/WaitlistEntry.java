package cn.xuetu.waitlist.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("class_waitlist")
public class WaitlistEntry {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;

    public Long classId;

    public Long orderId;
    public String status;
    public LocalDateTime offeredAt;
    public LocalDateTime expiresAt;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
