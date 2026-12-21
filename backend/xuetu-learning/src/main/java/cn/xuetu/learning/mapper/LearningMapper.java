package cn.xuetu.learning.mapper;

import cn.xuetu.learning.entity.LearningRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LearningMapper extends BaseMapper<LearningRecord> {}
