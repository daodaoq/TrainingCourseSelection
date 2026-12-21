package cn.xuetu.finance.mapper;

import cn.xuetu.finance.dto.DailyFinance;
import cn.xuetu.finance.dto.FinanceTotals;
import cn.xuetu.finance.dto.TransactionLabel;
import cn.xuetu.finance.entity.PaymentTransaction;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PaymentTransactionMapper extends BaseMapper<PaymentTransaction> {
    @Select(
            """
            <script>
            SELECT COALESCE(SUM(CASE WHEN type = 'PAYMENT' THEN amount ELSE 0 END), 0) AS payment,
                   COALESCE(SUM(CASE WHEN type = 'REFUND' THEN amount ELSE 0 END), 0) AS refund,
                   COUNT(CASE WHEN type = 'PAYMENT' THEN 1 END) AS payment_count,
                   COUNT(CASE WHEN type = 'REFUND' THEN 1 END) AS refund_count
            FROM payment_transaction
            <if test="studentId != null">WHERE student_id = #{studentId}</if>
            </script>
            """)
    FinanceTotals totals(@Param("studentId") Long studentId);

    @Select(
            """
            SELECT DATE(created_at) AS date,
                   SUM(CASE WHEN type = 'PAYMENT' THEN amount ELSE 0 END) AS payment,
                   SUM(CASE WHEN type = 'REFUND' THEN amount ELSE 0 END) AS refund,
                   SUM(CASE WHEN type = 'PAYMENT' THEN amount
                            WHEN type = 'REFUND' THEN -amount ELSE 0 END) AS net_revenue
            FROM payment_transaction
            WHERE created_at >= #{from} AND created_at < #{to}
            GROUP BY DATE(created_at)
            ORDER BY DATE(created_at)
            """)
    List<DailyFinance> daily(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            """
            <script>
            SELECT p.id, s.display_name AS student_name, c.title AS course_title
            FROM payment_transaction p
            JOIN student s ON s.id = p.student_id
            JOIN enrollment_order o ON o.id = p.order_id
            JOIN course c ON c.id = o.course_id
            WHERE p.id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    List<TransactionLabel> labels(@Param("ids") List<Long> ids);
}
