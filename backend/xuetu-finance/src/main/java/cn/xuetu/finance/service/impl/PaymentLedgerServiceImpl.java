package cn.xuetu.finance.service.impl;

import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.finance.entity.InvoiceEvent;
import cn.xuetu.finance.entity.InvoiceRequest;
import cn.xuetu.finance.entity.PaymentTransaction;
import cn.xuetu.finance.mapper.InvoiceEventMapper;
import cn.xuetu.finance.mapper.InvoiceRequestMapper;
import cn.xuetu.finance.mapper.PaymentTransactionMapper;
import cn.xuetu.finance.service.PaymentLedgerService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class PaymentLedgerServiceImpl implements PaymentLedgerService {
    private final PaymentTransactionMapper transactions;
    private final InvoiceRequestMapper invoices;
    private final InvoiceEventMapper events;
    private final NotificationPublisher notifications;

    public PaymentLedgerServiceImpl(
            PaymentTransactionMapper transactions,
            InvoiceRequestMapper invoices,
            InvoiceEventMapper events,
            NotificationPublisher notifications) {
        this.transactions = transactions;
        this.invoices = invoices;
        this.events = events;
        this.notifications = notifications;
    }

    @Override
    public void payment(long studentId, long orderId, String orderNo, BigDecimal amount) {
        insert(studentId, orderId, orderNo, amount, "PAYMENT", "PAY-");
    }

    @Override
    public void refund(long studentId, long orderId, String orderNo, BigDecimal amount) {
        insert(studentId, orderId, orderNo, amount, "REFUND", "REF-");
        var candidate =
                invoices.selectOne(new QueryWrapper<InvoiceRequest>().eq("order_id", orderId));
        if (candidate == null) {
            return;
        }
        InvoiceRequest invoice = invoices.lock(candidate.id);
        if ("VOID".equals(invoice.status)) {
            return;
        }
        invoice.status = "VOID";
        invoice.adminNote = "订单已退费，模拟发票作废";
        invoice.handledAt = LocalDateTime.now();
        invoices.updateById(invoice);
        InvoiceEvent event = new InvoiceEvent();
        event.invoiceId = invoice.id;
        event.actorId = studentId;
        event.type = "VOID";
        event.description = "订单退费，模拟发票已作废";
        event.createdAt = LocalDateTime.now();
        events.insert(event);
        notifications.publish(studentId, "FINANCE", "发票已作废", orderNo + " · 订单退费已完成", "/finance");
    }

    private void insert(
            long student,
            long order,
            String orderNo,
            BigDecimal amount,
            String type,
            String prefix) {
        PaymentTransaction transaction = new PaymentTransaction();
        transaction.studentId = student;
        transaction.orderId = order;
        transaction.orderNo = orderNo;
        transaction.transactionNo = prefix + orderNo;
        transaction.type = type;
        transaction.amount = amount;
        transaction.channel = "SIMULATED";
        transaction.createdAt = LocalDateTime.now();
        transactions.insert(transaction);
    }
}
