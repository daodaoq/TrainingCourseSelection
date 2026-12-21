package cn.xuetu.finance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("invoice_event")
public class InvoiceEvent {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long invoiceId;

    public Long actorId;
    public String type;
    public String description;
    public LocalDateTime createdAt;
}
