package cn.xuetu.enrollment.mapper;

import cn.xuetu.enrollment.dto.ClassRosterEntry;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ClassRosterMapper {
    @Select(
            """
            SELECT s.id AS student_id,
                   s.display_name,
                   s.email,
                   s.phone,
                   COALESCE(l.progress, 0) AS progress,
                   COALESCE(l.status, 'ACTIVE') AS learning_status
              FROM enrollment_order o
              JOIN student s ON s.id = o.student_id
              LEFT JOIN learning_record l ON l.order_id = o.id
             WHERE o.class_id = #{classId}
               AND o.status = 'PAID'
             ORDER BY s.display_name, s.id
            """)
    List<ClassRosterEntry> enrolled(@Param("classId") long classId);

    @Select(
            """
            SELECT COUNT(*)
              FROM enrollment_order
             WHERE class_id = #{classId}
               AND status = 'PAID'
            """)
    long countEnrolled(@Param("classId") long classId);
}
