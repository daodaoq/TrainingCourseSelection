package cn.xuetu.attachment.mapper;

import cn.xuetu.attachment.entity.BusinessAttachment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BusinessAttachmentMapper extends BaseMapper<BusinessAttachment> {
    @Select("SELECT id FROM teaching_assignment WHERE id=#{id} FOR UPDATE")
    Long lockAssignment(@Param("id") long id);
}
