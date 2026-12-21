package cn.xuetu.finance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("invoice_request")
public class InvoiceRequest {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long orderId;

    public Long studentId;

    public Long handlerId;
    public String invoiceTitle;
    public String taxNo;
    public String email;
    public String titleType;
    public String status;
    public String invoiceNo;
    public String adminNote;
    public BigDecimal amount;
    public LocalDateTime appliedAt;
    public LocalDateTime handledAt;
}
