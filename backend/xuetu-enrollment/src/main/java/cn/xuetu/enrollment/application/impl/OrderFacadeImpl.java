package cn.xuetu.enrollment.application.impl;

import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.CouponPolicy;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.enrollment.application.OrderFacade;
import cn.xuetu.enrollment.dto.CheckoutPreview;
import cn.xuetu.enrollment.dto.OrderCenterView;
import cn.xuetu.enrollment.dto.OrderView;
import cn.xuetu.enrollment.service.EnrollmentService;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class OrderFacadeImpl implements OrderFacade {
    private final CatalogService catalog;
    private final EnrollmentService orders;
    private final CouponPolicy coupons;

    public OrderFacadeImpl(CatalogService catalog, EnrollmentService orders, CouponPolicy coupons) {
        this.catalog = catalog;
        this.orders = orders;
        this.coupons = coupons;
    }

    @Override
    public CheckoutPreview checkout(long studentId, long classId, Long couponId) {
        var training = catalog.classView(classId);
        var eligibility = orders.eligibility(studentId, classId);
        var quote = coupons.quote(studentId, training.courseId(), training.price(), couponId);
        return new CheckoutPreview(
                training,
                eligibility,
                quote.payableAmount(),
                quote,
                48,
                "未开班的已缴费订单支持全额模拟退费；待缴费订单可取消。");
    }

    @Override
    public OrderCenterView center(long studentId, String status, String keyword, PageQuery page) {
        var all = orders.list(studentId, null);
        long pending = all.stream().filter(o -> "PENDING".equals(o.status())).count();
        long paid = all.stream().filter(o -> "PAID".equals(o.status())).count();
        BigDecimal totalPaid =
                all.stream()
                        .filter(o -> "PAID".equals(o.status()))
                        .map(OrderView::amount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        String search = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
        var filtered =
                all.stream()
                        .filter(
                                o ->
                                        status == null
                                                || status.isBlank()
                                                || status.equals(o.status()))
                        .filter(
                                o ->
                                        (o.orderNo() + " " + o.courseTitle() + " " + o.className())
                                                .toLowerCase(Locale.ROOT)
                                                .contains(search))
                        .toList();
        return new OrderCenterView(
                all.size(),
                pending,
                paid,
                all.size() - pending - paid,
                totalPaid,
                PageResult.slice(filtered, page));
    }
}
