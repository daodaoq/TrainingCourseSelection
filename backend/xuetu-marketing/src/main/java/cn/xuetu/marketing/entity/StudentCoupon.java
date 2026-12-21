package cn.xuetu.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("student_coupon")
public class StudentCoupon {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;

    public Long campaignId;

    public Long courseId;

    public Long orderId;
    public String title;
    public String discountType;
    public String status;
    public BigDecimal discountValue;
    public BigDecimal minSpend;
    public LocalDateTime claimedAt;
    public LocalDateTime expiresAt;
}
