package cn.xuetu.finance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("payment_transaction")
public class PaymentTransaction {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String transactionNo;

    public String orderNo;

    public String type;

    public String channel;
    public Long studentId;
    public Long orderId;
    public BigDecimal amount;
    public LocalDateTime createdAt;
}
