package cn.xuetu.marketing.mapper;

import cn.xuetu.marketing.entity.CouponCampaign;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CouponCampaignMapper extends BaseMapper<CouponCampaign> {
    @Select("SELECT * FROM coupon_campaign WHERE id=#{id} FOR UPDATE")
    CouponCampaign lock(@Param("id") long id);
}
