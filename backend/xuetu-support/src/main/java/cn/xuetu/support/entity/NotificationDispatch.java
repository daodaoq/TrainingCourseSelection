package cn.xuetu.support.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("notification_dispatch")
public class NotificationDispatch {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long studentId;
    public String type;
    public String title;
    public String content;
    public String link;
    public LocalDateTime createdAt;
    public LocalDateTime deliveredAt;
}
