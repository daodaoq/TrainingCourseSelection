package cn.xuetu.finance.service.impl;

import cn.xuetu.auth.mapper.StudentMapper;
import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.finance.dto.DailyFinance;
import cn.xuetu.finance.dto.FinanceSummary;
import cn.xuetu.finance.dto.TransactionView;
import cn.xuetu.finance.entity.InvoiceRequest;
import cn.xuetu.finance.entity.PaymentTransaction;
import cn.xuetu.finance.mapper.InvoiceRequestMapper;
import cn.xuetu.finance.mapper.PaymentTransactionMapper;
import cn.xuetu.finance.service.FinanceService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class FinanceServiceImpl implements FinanceService {
    private final PaymentTransactionMapper transactions;
    private final InvoiceRequestMapper invoices;
    private final StudentMapper students;
    private final EnrollmentService orders;

    public FinanceServiceImpl(
            PaymentTransactionMapper transactions,
            InvoiceRequestMapper invoices,
            StudentMapper students,
            EnrollmentService orders) {
        this.transactions = transactions;
        this.invoices = invoices;
        this.students = students;
        this.orders = orders;
    }

    @Override
    public FinanceSummary summary(Long studentId) {
        var rows = transactions.selectList(filter(studentId, null, null, null, null));
        BigDecimal paid = total(rows, "PAYMENT");
        BigDecimal refund = total(rows, "REFUND");
        return new FinanceSummary(
                paid,
                refund,
                paid.subtract(refund),
                rows.stream().filter(t -> "PAYMENT".equals(t.type)).count(),
                rows.stream().filter(t -> "REFUND".equals(t.type)).count(),
                invoiceCount(studentId, "PENDING"),
                invoiceCount(studentId, "ISSUED"));
    }

    @Override
    public PageResult<TransactionView> transactions(
            Long studentId,
            String type,
            String keyword,
            LocalDate from,
            LocalDate to,
            PageQuery page) {
        QueryWrapper<PaymentTransaction> q = filter(studentId, type, keyword, from, to);
        long total = transactions.selectCount(q);
        if (page.offset() >= total) return PageResult.of(List.of(), total, page);
        var rows =
                transactions.selectList(
                        q.orderByDesc("created_at", "id")
                                .last("LIMIT " + page.offset() + "," + page.size()));
        return PageResult.of(rows.stream().map(this::view).toList(), total, page);
    }

    @Override
    public List<DailyFinance> daily(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(13) : from;
        if (end.isBefore(start) || start.plusDays(90).isBefore(end))
            throw ApiException.bad("统计日期范围不可超过 90 天");
        var rows = transactions.selectList(filter(null, null, null, start, end));
        List<DailyFinance> result = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            LocalDate current = day;
            var dayRows =
                    rows.stream().filter(t -> t.createdAt.toLocalDate().equals(current)).toList();
            BigDecimal paid = total(dayRows, "PAYMENT"), refund = total(dayRows, "REFUND");
            result.add(new DailyFinance(day, paid, refund, paid.subtract(refund)));
        }
        return result;
    }

    @Override
    public byte[] csv(LocalDate from, LocalDate to, String type) {
        var rows =
                transactions.selectList(
                        filter(null, type, null, from, to)
                                .orderByDesc("created_at", "id")
                                .last("LIMIT 10000"));
        StringBuilder csv = new StringBuilder("\uFEFF流水号,订单号,学员,课程,类型,金额,渠道,时间\r\n");
        for (PaymentTransaction row : rows) {
            var view = view(row);
            csv.append(csvCell(row.transactionNo))
                    .append(',')
                    .append(csvCell(row.orderNo))
                    .append(',')
                    .append(csvCell(view.studentName()))
                    .append(',')
                    .append(csvCell(view.courseTitle()))
                    .append(',')
                    .append(csvCell(row.type))
                    .append(',')
                    .append(row.amount)
                    .append(',')
                    .append(csvCell(row.channel))
                    .append(',')
                    .append(csvCell(row.createdAt.toString()))
                    .append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private QueryWrapper<PaymentTransaction> filter(
            Long student, String type, String keyword, LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) throw ApiException.bad("结束日期不可早于开始日期");
        var q = new QueryWrapper<PaymentTransaction>();
        if (student != null) q.eq("student_id", student);
        if (type != null && !type.isBlank()) {
            if (!List.of("PAYMENT", "REFUND").contains(type)) throw ApiException.bad("流水类型无效");
            q.eq("type", type);
        }
        if (keyword != null && !keyword.isBlank())
            q.and(w -> w.like("transaction_no", keyword).or().like("order_no", keyword));
        if (from != null) q.ge("created_at", from.atStartOfDay());
        if (to != null) q.lt("created_at", to.plusDays(1).atStartOfDay());
        return q;
    }

    private BigDecimal total(List<PaymentTransaction> rows, String type) {
        return rows.stream()
                .filter(t -> type.equals(t.type))
                .map(t -> t.amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long invoiceCount(Long student, String status) {
        var q = new QueryWrapper<InvoiceRequest>().eq("status", status);
        if (student != null) q.eq("student_id", student);
        return invoices.selectCount(q);
    }

    private TransactionView view(PaymentTransaction transaction) {
        var order = orders.detail(transaction.studentId, transaction.orderId);
        return new TransactionView(
                transaction,
                students.selectById(transaction.studentId).displayName,
                order.courseTitle());
    }
}
