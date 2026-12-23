package cn.xuetu.resource.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ResourceAccessMapper {
    @Insert(
            """
            INSERT INTO course_resource_access
                (resource_id,student_id,first_access_at,last_access_at,access_count)
            VALUES (#{resource},#{student},NOW(),NOW(),1)
            ON DUPLICATE KEY UPDATE last_access_at=NOW(), access_count=access_count+1
            """)
    void record(@Param("resource") long resource, @Param("student") long student);

    @Select("SELECT COUNT(*) FROM course_resource_access WHERE resource_id=#{id}")
    long readers(@Param("id") long id);

    @Select(
            "SELECT COUNT(*) FROM course_resource_access WHERE resource_id=#{resource} AND student_id=#{student}")
    long accessed(@Param("resource") long resource, @Param("student") long student);
}
