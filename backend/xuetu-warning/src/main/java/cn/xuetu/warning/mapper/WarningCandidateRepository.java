package cn.xuetu.warning.mapper;

import cn.xuetu.warning.dto.WarningCandidate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Set-based risk detection over authoritative teaching, examination and learning records. */
@Repository
public class WarningCandidateRepository {
    private final JdbcTemplate jdbc;

    public WarningCandidateRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String BASE =
            """
            SELECT l.student_id,s.display_name,l.id AS record_id,l.class_id,
                   c.title AS course_title,t.name AS class_name,
            """;
    private static final String JOINS =
            """
            FROM learning_record l
            JOIN student s ON s.id=l.student_id
            JOIN training_class t ON t.id=l.class_id
            JOIN course c ON c.id=t.course_id
            """;
    private static final String ACTIVE =
            " l.status IN ('ACTIVE','COMPLETED') AND t.start_date<=CURRENT_DATE ";

    public List<WarningCandidate> detect() {
        String sql =
                BASE
                        + """
                   'PROGRESS' AS warning_type,0 AS target_id,
                   CASE WHEN l.progress<=20 AND CURRENT_DATE>=t.end_date THEN 'HIGH' ELSE 'MEDIUM' END AS severity,
                   CONCAT('当前进度 ',l.progress,'%，按班期预计约 ',
                   LEAST(100,FLOOR(100*DATEDIFF(CURRENT_DATE,t.start_date)/GREATEST(1,DATEDIFF(t.end_date,t.start_date)))),'%，建议补齐课时。') AS detail
                """
                        + JOINS
                        + " WHERE "
                        + ACTIVE
                        + """
                   AND LEAST(100,FLOOR(100*DATEDIFF(CURRENT_DATE,t.start_date)/GREATEST(1,DATEDIFF(t.end_date,t.start_date)))) - l.progress >= 20
                UNION ALL
                """
                        + BASE
                        + """
                   'INACTIVE',0,'MEDIUM',CONCAT('已 ',DATEDIFF(CURRENT_DATE,l.updated_at),' 天未更新学习进度，建议继续学习。')
                """
                        + JOINS
                        + " WHERE "
                        + ACTIVE
                        + """
                   AND DATEDIFF(CURRENT_DATE,l.updated_at)>=7 AND DATEDIFF(CURRENT_DATE,t.start_date)>=7 AND l.progress<100
                UNION ALL
                """
                        + BASE
                        + """
                   'ASSIGNMENT',a.id,'HIGH',CONCAT('作业「',a.title,'」已截止，尚无提交记录。')
                """
                        + JOINS
                        + """
                JOIN teaching_assignment a ON a.class_id=l.class_id
                LEFT JOIN assignment_submission x ON x.assignment_id=a.id AND x.student_id=l.student_id
                WHERE
                """
                        + ACTIVE
                        + """
                   AND a.deadline<NOW() AND x.id IS NULL
                UNION ALL
                """
                        + BASE
                        + """
                   'EXAM',p.id,'HIGH',CONCAT('必考「',p.title,'」已截止，尚未通过考核。')
                """
                        + JOINS
                        + """
                JOIN exam_paper p ON p.class_id=l.class_id
                WHERE
                """
                        + ACTIVE
                        + """
                   AND p.is_required=TRUE AND (p.status='CLOSED' OR (p.status='PUBLISHED' AND p.end_at<NOW()))
                   AND NOT EXISTS(SELECT 1 FROM exam_attempt e WHERE e.paper_id=p.id AND e.student_id=l.student_id AND e.passed=TRUE)
                """;
        return jdbc.query(
                sql,
                (rs, n) ->
                        new WarningCandidate(
                                rs.getLong("student_id"),
                                rs.getString("display_name"),
                                rs.getLong("record_id"),
                                rs.getLong("class_id"),
                                rs.getString("course_title"),
                                rs.getString("class_name"),
                                rs.getString("warning_type"),
                                rs.getLong("target_id"),
                                rs.getString("severity"),
                                rs.getString("detail")));
    }
}
