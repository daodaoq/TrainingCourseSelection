package cn.xuetu.enrollment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("enrollment_order")
public class EnrollmentOrder {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String orderNo;

    public String status;
    public Long studentId;
    public Long classId;
    public Long courseId;
    public BigDecimal amount;
    public LocalDateTime createdAt;
    public LocalDateTime paidAt;
    public LocalDateTime refundedAt;
}
