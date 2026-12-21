package cn.xuetu.catalog.mapper;

import cn.xuetu.catalog.entity.TrainingClass;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TrainingClassMapper extends BaseMapper<TrainingClass> {
    @Select("SELECT * FROM training_class WHERE id=#{id} FOR UPDATE")
    TrainingClass lock(@Param("id") long id);
}
