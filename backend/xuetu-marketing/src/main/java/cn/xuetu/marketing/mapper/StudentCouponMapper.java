package cn.xuetu.marketing.mapper;

import cn.xuetu.marketing.entity.StudentCoupon;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface StudentCouponMapper extends BaseMapper<StudentCoupon> {
    @Select("SELECT * FROM student_coupon WHERE id=#{id} FOR UPDATE")
    StudentCoupon lock(@Param("id") long id);
}
