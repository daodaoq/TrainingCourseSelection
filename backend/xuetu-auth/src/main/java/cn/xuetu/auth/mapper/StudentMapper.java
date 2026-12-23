package cn.xuetu.auth.mapper;

import cn.xuetu.auth.dto.AccountAdminView;
import cn.xuetu.auth.dto.SessionAccount;
import cn.xuetu.auth.entity.Student;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {
    @Update("UPDATE student SET avatar_version=#{version} WHERE id=#{id}")
    void updateAvatarVersion(@Param("id") long id, @Param("version") String version);

    @Select("SELECT id FROM student WHERE id=#{id} FOR UPDATE")
    Long lock(@Param("id") long id);

    @Select("SELECT role FROM student_role WHERE student_id=#{id}")
    String role(@Param("id") long id);

    @Select("SELECT * FROM student WHERE id=#{id} FOR UPDATE")
    Student lockStudent(@Param("id") long id);

    @Select(
            """
            SELECT s.id, COALESCE(r.role, 'STUDENT') AS role,
                   COALESCE(a.enabled, TRUE) AS enabled,
                   COALESCE(a.session_version, 0) AS session_version
            FROM student s
            LEFT JOIN student_role r ON r.student_id = s.id
            LEFT JOIN student_account_setting a ON a.student_id = s.id
            WHERE s.id = #{id}
            """)
    SessionAccount sessionAccount(@Param("id") long id);

    String ACCOUNT_FILTER =
            """
            FROM student s
            LEFT JOIN student_role r ON r.student_id = s.id
            LEFT JOIN student_account_setting a ON a.student_id = s.id
            WHERE COALESCE(r.role, 'STUDENT') = 'STUDENT'
            <if test="keyword != null">
                AND (s.username LIKE #{keyword} ESCAPE '!' OR s.display_name LIKE #{keyword} ESCAPE '!'
                     OR s.email LIKE #{keyword} ESCAPE '!' OR s.phone LIKE #{keyword} ESCAPE '!')
            </if>
            """;

    @Select("<script> SELECT COUNT(*) " + ACCOUNT_FILTER + "</script>")
    long learnerAccountCount(@Param("keyword") String keyword);

    @Select(
            "<script> SELECT s.id, s.username, s.display_name, s.email, s.phone, "
                    + "COALESCE(a.enabled, TRUE) AS enabled, a.last_login_at, a.created_at "
                    + ACCOUNT_FILTER
                    + " ORDER BY s.id LIMIT #{size} OFFSET #{offset} </script>")
    List<AccountAdminView> learnerAccounts(
            @Param("keyword") String keyword,
            @Param("offset") long offset,
            @Param("size") int size);
}
