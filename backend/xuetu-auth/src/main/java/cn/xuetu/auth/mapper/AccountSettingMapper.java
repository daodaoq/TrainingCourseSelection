package cn.xuetu.auth.mapper;

import cn.xuetu.auth.entity.AccountSetting;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AccountSettingMapper extends BaseMapper<AccountSetting> {
    @Select("SELECT * FROM student_account_setting WHERE student_id=#{id} FOR UPDATE")
    AccountSetting lock(@Param("id") long id);
}
