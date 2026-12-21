package cn.xuetu.support.mapper;

import cn.xuetu.support.entity.Ticket;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TicketMapper extends BaseMapper<Ticket> {
    @Select("SELECT * FROM service_ticket WHERE id=#{id} FOR UPDATE")
    Ticket lock(@Param("id") long id);
}
