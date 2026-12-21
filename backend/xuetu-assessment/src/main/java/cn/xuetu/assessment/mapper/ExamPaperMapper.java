package cn.xuetu.assessment.mapper;

import cn.xuetu.assessment.entity.ExamPaper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ExamPaperMapper extends BaseMapper<ExamPaper> {
    @Select("SELECT * FROM exam_paper WHERE id=#{id} FOR UPDATE")
    ExamPaper lock(@Param("id") long id);
}
