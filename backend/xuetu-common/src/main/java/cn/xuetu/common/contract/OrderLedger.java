package cn.xuetu.common.contract;

import java.math.BigDecimal;

/** Accounting entries are committed atomically with order status changes. */
public interface OrderLedger {
    void payment(long studentId, long orderId, String orderNo, BigDecimal amount);

    void refund(long studentId, long orderId, String orderNo, BigDecimal amount);
}
