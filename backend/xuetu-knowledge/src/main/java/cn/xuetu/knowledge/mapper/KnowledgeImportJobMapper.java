package cn.xuetu.knowledge.mapper;

import cn.xuetu.knowledge.entity.KnowledgeImportJob;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface KnowledgeImportJobMapper extends BaseMapper<KnowledgeImportJob> {
    @Select("SELECT * FROM knowledge_import_job WHERE id=#{id} FOR UPDATE")
    KnowledgeImportJob lock(@Param("id") long id);

    @Insert(
            "INSERT INTO knowledge_import_quota(owner_id) VALUES (#{owner}) ON DUPLICATE KEY UPDATE owner_id = #{owner}")
    int ensureQuotaOwner(@Param("owner") long owner);

    @Select("SELECT owner_id FROM knowledge_import_quota WHERE owner_id = #{owner} FOR UPDATE")
    Long lockQuotaOwner(@Param("owner") long owner);
}
