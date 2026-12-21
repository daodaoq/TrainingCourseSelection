package cn.xuetu.waitlist.mapper;

import cn.xuetu.waitlist.entity.WaitlistEntry;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WaitlistMapper extends BaseMapper<WaitlistEntry> {}
