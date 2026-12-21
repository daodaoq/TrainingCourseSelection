package cn.xuetu.auth.mapper;

import cn.xuetu.auth.entity.Student;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {
    @Select("SELECT id FROM student WHERE id=#{id} FOR UPDATE")
    Long lock(@Param("id") long id);

    @Select("SELECT role FROM student_role WHERE student_id=#{id}")
    String role(@Param("id") long id);

    @Select("SELECT * FROM student WHERE id=#{id} FOR UPDATE")
    Student lockStudent(@Param("id") long id);
}
