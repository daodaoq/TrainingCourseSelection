package cn.xuetu.teaching.mapper;

import cn.xuetu.teaching.entity.Submission;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SubmissionMapper extends BaseMapper<Submission> {
    @Select("SELECT * FROM assignment_submission WHERE id=#{id} FOR UPDATE")
    Submission lock(@Param("id") long id);
}
