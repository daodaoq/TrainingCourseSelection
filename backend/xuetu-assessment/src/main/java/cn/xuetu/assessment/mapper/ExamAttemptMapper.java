package cn.xuetu.assessment.mapper;

import cn.xuetu.assessment.entity.ExamAttempt;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ExamAttemptMapper extends BaseMapper<ExamAttempt> {
    @Select("SELECT * FROM exam_attempt WHERE id=#{id} FOR UPDATE")
    ExamAttempt lock(@Param("id") long id);
}
