package cn.xuetu.enrollment.application;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.enrollment.dto.CheckoutPreview;
import cn.xuetu.enrollment.dto.OrderCenterView;

public interface OrderFacade {
    CheckoutPreview checkout(long studentId, long classId, Long couponId);

    OrderCenterView center(long studentId, String status, String keyword, PageQuery page);
}
