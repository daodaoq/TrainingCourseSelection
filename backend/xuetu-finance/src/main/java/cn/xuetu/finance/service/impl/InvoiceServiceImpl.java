package cn.xuetu.finance.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.common.contract.NotificationPublisher;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.finance.dto.InvoiceApplyRequest;
import cn.xuetu.finance.dto.InvoiceReviewRequest;
import cn.xuetu.finance.dto.InvoiceView;
import cn.xuetu.finance.entity.InvoiceEvent;
import cn.xuetu.finance.entity.InvoiceRequest;
import cn.xuetu.finance.mapper.InvoiceEventMapper;
import cn.xuetu.finance.mapper.InvoiceRequestMapper;
import cn.xuetu.finance.service.InvoiceService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceServiceImpl implements InvoiceService {
    private final InvoiceRequestMapper invoices;
    private final InvoiceEventMapper events;
    private final EnrollmentService orders;
    private final StudentMapper students;
    private final NotificationPublisher notifications;

    public InvoiceServiceImpl(
            InvoiceRequestMapper invoices,
            InvoiceEventMapper events,
            EnrollmentService orders,
            StudentMapper students,
            NotificationPublisher notifications) {
        this.invoices = invoices;
        this.events = events;
        this.orders = orders;
        this.students = students;
        this.notifications = notifications;
    }

    @Override
    public List<InvoiceView> myInvoices(long studentId) {
        return invoices
                .selectList(
                        new QueryWrapper<InvoiceRequest>()
                                .eq("student_id", studentId)
                                .orderByDesc("applied_at"))
                .stream()
                .map(this::view)
                .toList();
    }

    @Override
    public List<InvoiceView> adminInvoices(String status) {
        var query = new QueryWrapper<InvoiceRequest>();
        if (status != null && !status.isBlank()) {
            query.eq("status", status);
        }
        return invoices.selectList(query.orderByDesc("applied_at", "id")).stream()
                .map(this::view)
                .toList();
    }

    @Override
    @Transactional
    public InvoiceView apply(long studentId, InvoiceApplyRequest request) {
        students.lock(studentId);
        var order = orders.detail(studentId, request.orderId());
        if (!"PAID".equals(order.status())) {
            throw ApiException.conflict("仅已缴费订单可申请模拟发票");
        }
        if (!List.of("PERSONAL", "COMPANY").contains(request.titleType())) {
            throw ApiException.bad("请选择个人或企业抬头");
        }
        if ("COMPANY".equals(request.titleType())
                && (request.taxNo() == null || request.taxNo().isBlank())) {
            throw ApiException.bad("企业发票须填写税号");
        }
        InvoiceRequest candidate =
                invoices.selectOne(new QueryWrapper<InvoiceRequest>().eq("order_id", order.id()));
        InvoiceRequest invoice =
                candidate == null ? new InvoiceRequest() : invoices.lock(candidate.id);
        if (candidate != null && !"REJECTED".equals(invoice.status)) {
            throw ApiException.conflict("该订单已有发票申请记录");
        }
        invoice.orderId = order.id();
        invoice.studentId = studentId;
        invoice.invoiceTitle = request.invoiceTitle().strip();
        invoice.taxNo = request.taxNo() == null ? "" : request.taxNo().strip();
        invoice.titleType = request.titleType();
        invoice.email = request.email();
        invoice.amount = order.amount();
        invoice.status = "PENDING";
        invoice.appliedAt = LocalDateTime.now();
        invoice.adminNote = "";
        if (candidate == null) {
            invoices.insert(invoice);
        } else {
            invoices.updateById(invoice);
        }
        event(invoice.id, studentId, "APPLIED", "已提交模拟发票申请");
        notifications.publish(
                studentId, "FINANCE", "开票申请已提交", order.courseTitle() + " · 等待教务审核", "/finance");
        return view(invoice);
    }

    @Override
    @Transactional
    public InvoiceView review(long administrator, long invoiceId, InvoiceReviewRequest request) {
        InvoiceRequest invoice = invoices.lock(invoiceId);
        if (invoice == null) {
            throw ApiException.missing("发票申请不存在");
        }
        if (!"PENDING".equals(invoice.status)) {
            throw ApiException.conflict("发票申请已处理");
        }
        var order = orders.detail(invoice.studentId, invoice.orderId);
        if (!"PAID".equals(order.status())) {
            throw ApiException.conflict("订单已退费或取消，不能开票");
        }
        if ("ISSUE".equals(request.decision())) {
            invoice.status = "ISSUED";
            invoice.invoiceNo =
                    "XT-INV-"
                            + UUID.randomUUID()
                                    .toString()
                                    .replace("-", "")
                                    .substring(0, 16)
                                    .toUpperCase(Locale.ROOT);
        } else if ("REJECT".equals(request.decision())) {
            if (request.note() == null || request.note().isBlank()) {
                throw ApiException.bad("驳回时须填写原因");
            }
            invoice.status = "REJECTED";
        } else {
            throw ApiException.bad("审核结果无效");
        }
        invoice.handlerId = administrator;
        invoice.handledAt = LocalDateTime.now();
        invoice.adminNote = request.note() == null ? "" : request.note();
        invoices.updateById(invoice);
        event(
                invoice.id,
                administrator,
                invoice.status,
                invoice.adminNote.isBlank() ? "教务审核通过" : invoice.adminNote);
        notifications.publish(
                invoice.studentId,
                "FINANCE",
                "ISSUED".equals(invoice.status) ? "模拟发票已开具" : "开票申请未通过",
                order.orderNo()
                        + " · "
                        + ("ISSUED".equals(invoice.status) ? invoice.invoiceNo : invoice.adminNote),
                "/finance");
        return view(invoice);
    }

    private void event(long invoice, long actor, String type, String description) {
        InvoiceEvent event = new InvoiceEvent();
        event.invoiceId = invoice;
        event.actorId = actor;
        event.type = type;
        event.description = description;
        event.createdAt = LocalDateTime.now();
        events.insert(event);
    }

    private InvoiceView view(InvoiceRequest invoice) {
        var order = orders.detail(invoice.studentId, invoice.orderId);
        return new InvoiceView(
                invoice,
                students.selectById(invoice.studentId).displayName,
                order.orderNo(),
                order.courseTitle(),
                events.selectList(
                        new QueryWrapper<InvoiceEvent>()
                                .eq("invoice_id", invoice.id)
                                .orderByAsc("created_at", "id")));
    }
}
