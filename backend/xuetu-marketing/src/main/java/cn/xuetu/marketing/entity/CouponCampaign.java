package cn.xuetu.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("coupon_campaign")
public class CouponCampaign {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String title;

    public String description;

    public String discountType;

    public String status;
    public BigDecimal discountValue;
    public BigDecimal minSpend;
    public Long courseId;
    public Integer totalStock;
    public Integer claimedCount;
    public LocalDateTime startAt;
    public LocalDateTime endAt;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
