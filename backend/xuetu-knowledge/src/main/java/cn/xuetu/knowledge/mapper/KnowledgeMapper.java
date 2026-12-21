package cn.xuetu.knowledge.mapper;

import cn.xuetu.knowledge.entity.KnowledgeDocument;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface KnowledgeMapper extends BaseMapper<KnowledgeDocument> {

    @Select(
            """
            SELECT d.id
            FROM knowledge_document d
            WHERE d.index_state = 'PENDING' AND d.created_at < #{cutoff}
              AND NOT EXISTS (
                SELECT 1 FROM knowledge_import_job j
                WHERE j.document_id = d.id
                  AND (j.status IN ('PENDING', 'RUNNING')
                       OR (j.status = 'FAILED' AND j.attempts < 3))
              )
            ORDER BY d.id
            LIMIT 20
            """)
    List<Long> expiredDrafts(@Param("cutoff") LocalDateTime cutoff);
}
