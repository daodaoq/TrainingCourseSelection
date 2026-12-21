package cn.xuetu.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("student_account_setting")
public class AccountSetting {
    @TableId(type = IdType.INPUT)
    public Long studentId;

    public Boolean enabled;
    public Integer sessionVersion;
    public String bio;
    public String learningGoal;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
    public LocalDateTime lastLoginAt;
}
