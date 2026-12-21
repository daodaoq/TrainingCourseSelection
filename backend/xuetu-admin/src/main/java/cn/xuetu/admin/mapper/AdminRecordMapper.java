package cn.xuetu.admin.mapper;

import cn.xuetu.admin.dto.OrderTotals;
import cn.xuetu.admin.dto.RecordOwner;
import cn.xuetu.admin.dto.StudentView;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AdminRecordMapper {
    String STUDENTS =
            """
            FROM student s
            LEFT JOIN student_role r ON r.student_id = s.id
            WHERE COALESCE(r.role, 'STUDENT') = 'STUDENT'
            <if test="keyword != null">
                AND (s.display_name LIKE #{keyword} ESCAPE '!' OR s.username LIKE #{keyword} ESCAPE '!'
                     OR s.phone LIKE #{keyword} ESCAPE '!' OR s.email LIKE #{keyword} ESCAPE '!')
            </if>
            """;

    String ORDERS =
            """
            FROM enrollment_order o
            JOIN student s ON s.id = o.student_id
            LEFT JOIN student_role r ON r.student_id = s.id
            JOIN course c ON c.id = o.course_id
            WHERE COALESCE(r.role, 'STUDENT') = 'STUDENT'
            <if test="status != null">AND o.status = #{status}</if>
            <if test="keyword != null">
                AND (s.display_name LIKE #{keyword} ESCAPE '!' OR s.username LIKE #{keyword} ESCAPE '!'
                     OR c.title LIKE #{keyword} ESCAPE '!' OR o.order_no LIKE #{keyword} ESCAPE '!')
            </if>
            """;

    String LEARNING =
            """
            FROM learning_record l
            JOIN student s ON s.id = l.student_id
            LEFT JOIN student_role r ON r.student_id = s.id
            JOIN training_class t ON t.id = l.class_id
            JOIN course c ON c.id = t.course_id
            WHERE COALESCE(r.role, 'STUDENT') = 'STUDENT'
            <if test="status != null">AND l.status = #{status}</if>
            <if test="keyword != null">
                AND (s.display_name LIKE #{keyword} ESCAPE '!' OR s.username LIKE #{keyword} ESCAPE '!'
                     OR c.title LIKE #{keyword} ESCAPE '!' OR t.name LIKE #{keyword} ESCAPE '!')
            </if>
            """;

    String PAGE = " LIMIT #{limit} OFFSET #{offset} ";

    @Select("<script>SELECT COUNT(*) " + STUDENTS + "</script>")
    long studentCount(@Param("keyword") String keyword);

    @Select(
            "<script>SELECT s.id, s.username, s.display_name, s.phone, s.email "
                    + STUDENTS
                    + " ORDER BY s.id "
                    + PAGE
                    + "</script>")
    List<StudentView> students(
            @Param("keyword") String keyword,
            @Param("offset") Long offset,
            @Param("limit") Integer limit);

    @Select("<script>SELECT COUNT(*) " + ORDERS + "</script>")
    long orderCount(@Param("keyword") String keyword, @Param("status") String status);

    @Select(
            "<script>SELECT o.id, s.display_name AS student_name, s.username "
                    + ORDERS
                    + " ORDER BY o.created_at DESC, o.id DESC "
                    + PAGE
                    + "</script>")
    List<RecordOwner> orders(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("offset") Long offset,
            @Param("limit") Integer limit);

    @Select("<script>SELECT COUNT(*) " + LEARNING + "</script>")
    long learningCount(@Param("keyword") String keyword, @Param("status") String status);

    @Select(
            "<script>SELECT l.id, s.display_name AS student_name, s.username "
                    + LEARNING
                    + " ORDER BY l.updated_at DESC, l.id DESC "
                    + PAGE
                    + "</script>")
    List<RecordOwner> learning(
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("offset") Long offset,
            @Param("limit") Integer limit);

    @Select(
            """
            SELECT COUNT(*) AS total_orders,
                   COUNT(CASE WHEN o.status = 'PENDING' THEN 1 END) AS pending_orders,
                   COALESCE(SUM(CASE WHEN o.status = 'PAID' THEN o.amount ELSE 0 END), 0) AS paid_revenue
            FROM enrollment_order o
            LEFT JOIN student_role r ON r.student_id = o.student_id
            WHERE COALESCE(r.role, 'STUDENT') = 'STUDENT'
            """)
    OrderTotals orderTotals();
}
