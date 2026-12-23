package cn.xuetu.resource.mapper;

import cn.xuetu.resource.entity.CourseResource;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CourseResourceMapper extends BaseMapper<CourseResource> {
    @Select("SELECT * FROM course_resource WHERE id=#{id} FOR UPDATE")
    CourseResource lock(@Param("id") long id);
}
