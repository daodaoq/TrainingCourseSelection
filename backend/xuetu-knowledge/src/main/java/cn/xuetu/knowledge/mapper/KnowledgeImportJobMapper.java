package cn.xuetu.knowledge.mapper;

import cn.xuetu.knowledge.entity.KnowledgeImportJob;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface KnowledgeImportJobMapper extends BaseMapper<KnowledgeImportJob> {
    @Select("SELECT * FROM knowledge_import_job WHERE id=#{id} FOR UPDATE")
    KnowledgeImportJob lock(@Param("id") long id);
}
