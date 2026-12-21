package cn.xuetu.search.mapper;

import cn.xuetu.search.dto.OrderActivity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderActivityMapper {
    String COLUMNS =
            """
            SELECT e.id, e.order_id, o.order_no, o.student_id, e.event_type, e.description, e.created_at
            """;
    String FROM =
            """
            FROM order_event e JOIN enrollment_order o ON o.id = e.order_id
            """;
    String FILTER =
            """
            WHERE 1 = 1
            <if test="owner != null"> AND o.student_id = #{owner}</if>
            <if test="type != null"> AND e.event_type = #{type}</if>
            <if test="keyword != null">
                AND (e.description LIKE #{keyword} ESCAPE '!' OR o.order_no LIKE #{keyword} ESCAPE '!')
            </if>
            """;

    @Select(COLUMNS + FROM + " WHERE e.id = #{id}")
    OrderActivity one(@Param("id") long id);

    @Select(COLUMNS + FROM + " WHERE e.id > #{cursor} ORDER BY e.id LIMIT 200")
    List<OrderActivity> after(@Param("cursor") long cursor);

    @Select("<script> SELECT COUNT(*) " + FROM + FILTER + "</script>")
    long count(
            @Param("owner") Long owner,
            @Param("keyword") String keyword,
            @Param("type") String type);

    @Select(
            "<script>"
                    + COLUMNS
                    + FROM
                    + FILTER
                    + " ORDER BY e.created_at DESC, e.id DESC LIMIT #{size} OFFSET #{offset} </script>")
    List<OrderActivity> page(
            @Param("owner") Long owner,
            @Param("keyword") String keyword,
            @Param("type") String type,
            @Param("offset") long offset,
            @Param("size") int size);
}
