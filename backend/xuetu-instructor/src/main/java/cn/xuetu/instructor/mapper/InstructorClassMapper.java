package cn.xuetu.instructor.mapper;

import cn.xuetu.instructor.entity.InstructorClass;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface InstructorClassMapper extends BaseMapper<InstructorClass> {
    @Select("SELECT * FROM instructor_class WHERE class_id = #{classId} FOR UPDATE")
    InstructorClass lock(@Param("classId") long classId);
}
