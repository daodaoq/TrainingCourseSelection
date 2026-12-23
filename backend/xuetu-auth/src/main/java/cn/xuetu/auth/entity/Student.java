package cn.xuetu.auth.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("student")
public class Student {
    @TableId(type = IdType.AUTO)
    public Long id;

    public String username;

    public String displayName;

    public String phone;

    public String email;

    public String passwordSalt;

    public String passwordHash;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    public String avatarVersion;
}
