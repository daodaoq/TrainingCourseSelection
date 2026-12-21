package cn.xuetu.enrollment.service;

import cn.xuetu.catalog.dto.ClassView;
import cn.xuetu.enrollment.dto.EnrollmentEligibility;
import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.enrollment.entity.EnrollmentOrder;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Business service contract. */
public interface EnrollmentService {
    OrderView detail(long student, long id);

    List<OrderView> list(long student, String status);

    /** Internal read model assembly; caller must select authorized order IDs. */
    Map<Long, OrderView> viewsByIds(Collection<Long> ids);

    EnrollmentEligibility eligibility(long student, long classId);

    OrderView create(long student, long classId);

    OrderView create(long student, long classId, Long couponId);

    OrderView pay(long student, long orderId);

    OrderView cancel(long student, long orderId);

    List<ClassView> transferOptions(long student, long orderId);

    OrderView transfer(long student, long orderId, long targetId);

    OrderView refund(long student, long orderId);

    List<EnrollmentOrder> expiredCandidates();

    void expire(long student, long orderId);
}
