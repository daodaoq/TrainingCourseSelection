package cn.xuetu.warning.mapper;

import cn.xuetu.warning.entity.LearningWarning;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LearningWarningMapper extends BaseMapper<LearningWarning> {
    @Select("SELECT id FROM learning_warning_scan WHERE id=1 FOR UPDATE")
    long lockScan();

    @Select("SELECT * FROM learning_warning WHERE id=#{id} FOR UPDATE")
    LearningWarning lock(@Param("id") long id);
}
