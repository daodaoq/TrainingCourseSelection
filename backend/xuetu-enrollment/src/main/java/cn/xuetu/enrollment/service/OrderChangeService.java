package cn.xuetu.enrollment.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.enrollment.entity.OrderChangeRequest;
import java.util.List;

public interface OrderChangeService {
    OrderChangeRequest apply(long account, long orderId, String type, Long target, String reason);

    List<OrderChangeRequest> mine(long account);

    PageResult<OrderChangeRequest> queue(long account, String status, PageQuery page);

    OrderChangeRequest review(long account, long id, String decision, String note);

    OrderChangeRequest withdraw(long account, long id);
}
