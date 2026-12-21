package cn.xuetu.instructor.mapper;

import cn.xuetu.instructor.entity.Instructor;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface InstructorMapper extends BaseMapper<Instructor> {
    @Select("SELECT * FROM instructor_profile WHERE id=#{id} FOR UPDATE")
    Instructor lock(@Param("id") long id);

    @Insert("INSERT INTO student_role(student_id,role) VALUES(#{studentId},'TEACHER')")
    void addTeacherRole(@Param("studentId") long studentId);
}
