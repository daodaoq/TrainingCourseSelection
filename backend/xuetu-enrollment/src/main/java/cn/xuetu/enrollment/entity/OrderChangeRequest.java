package cn.xuetu.enrollment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("order_change_request")
public class OrderChangeRequest {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long orderId;
    public Long studentId;
    public Long pendingOrderId;
    public String changeType;
    public Long sourceClassId;
    public Long targetClassId;
    public String courseTitle;
    public String sourceClassName;
    public String targetClassName;
    public String orderNo;
    public BigDecimal amount;
    public String studentName;
    public String reason;
    public String status;
    public Long reviewerId;
    public String reviewNote;
    public LocalDateTime createdAt;
    public LocalDateTime reviewedAt;
}
