package cn.xuetu.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("admin_operation_log")
public class AdminOperationLog {
    @TableId(type = IdType.AUTO)
    public Long id;

    public Long actorId;
    public String actorName;
    public String requestId;
    public String method;
    public String targetPath;
    public Integer httpStatus;
    public Long durationMs;
    public LocalDateTime createdAt;
}
