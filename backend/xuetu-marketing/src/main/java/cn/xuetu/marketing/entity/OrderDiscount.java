package cn.xuetu.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("order_discount")
public class OrderDiscount {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long orderId;

    public Long studentCouponId;
    public BigDecimal originalAmount;
    public BigDecimal discountAmount;
    public BigDecimal payableAmount;
    public LocalDateTime createdAt;
}
