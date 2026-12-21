package cn.xuetu.support.mapper;

import cn.xuetu.support.entity.NotificationDispatch;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface NotificationDispatchMapper extends BaseMapper<NotificationDispatch> {
    @Select("SELECT * FROM notification_dispatch WHERE id = #{id} FOR UPDATE")
    NotificationDispatch lock(@Param("id") long id);
}
