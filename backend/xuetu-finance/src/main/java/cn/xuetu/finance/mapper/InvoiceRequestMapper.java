package cn.xuetu.finance.mapper;

import cn.xuetu.finance.entity.InvoiceRequest;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface InvoiceRequestMapper extends BaseMapper<InvoiceRequest> {
    @Select("SELECT * FROM invoice_request WHERE id=#{id} FOR UPDATE")
    InvoiceRequest lock(@Param("id") long id);
}
