package cn.xuetu.enrollment.mapper;

import cn.xuetu.enrollment.entity.OrderChangeRequest;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderChangeMapper extends BaseMapper<OrderChangeRequest> {
    @Select("SELECT * FROM order_change_request WHERE id=#{id} FOR UPDATE")
    OrderChangeRequest lock(@Param("id") long id);
}
