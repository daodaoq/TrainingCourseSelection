package cn.xuetu.finance.service.impl;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.common.exception.ApiException;
import cn.xuetu.finance.dto.DailyFinance;
import cn.xuetu.finance.dto.FinanceSummary;
import cn.xuetu.finance.dto.TransactionLabel;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class FinanceServiceImpl implements FinanceService {
    private final PaymentTransactionMapper transactions;
    private final InvoiceRequestMapper invoices;

    public FinanceServiceImpl(
            PaymentTransactionMapper transactions, InvoiceRequestMapper invoices) {
        this.transactions = transactions;
        this.invoices = invoices;
    }

    @Override
    public FinanceSummary summary(Long studentId) {
        var totals = transactions.totals(studentId);
        return new FinanceSummary(
                totals.payment(),
                totals.refund(),
                totals.payment().subtract(totals.refund()),
                totals.paymentCount(),
                totals.refundCount(),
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
        QueryWrapper<PaymentTransaction> query = filter(studentId, type, keyword, from, to);
        long total = transactions.selectCount(query);
        if (page.offset() >= total) {
            return PageResult.of(List.of(), total, page);
        }
        var rows =
                transactions.selectList(
                        query.orderByDesc("created_at", "id")
                                .last("LIMIT " + page.offset() + "," + page.size()));
        return PageResult.of(views(rows), total, page);
    }

    @Override
    public List<DailyFinance> daily(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(13) : from;
        if (end.isBefore(start) || start.plusDays(90).isBefore(end)) {
            throw ApiException.bad("统计日期范围不可超过 90 天");
        }
        var grouped =
                transactions.daily(start.atStartOfDay(), end.plusDays(1).atStartOfDay()).stream()
                        .collect(Collectors.toMap(DailyFinance::date, Function.identity()));
        List<DailyFinance> result = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            result.add(
                    grouped.getOrDefault(
                            day,
                            new DailyFinance(
                                    day, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)));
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
        for (TransactionView view : views(rows)) {
            PaymentTransaction row = view.transaction();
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

    private List<TransactionView> views(List<PaymentTransaction> rows) {
        Map<Long, TransactionLabel> labels = new HashMap<>();
        // Keep the IN clause bounded even for the full 10,000-row export.
        for (int start = 0; start < rows.size(); start += 1000) {
            var ids =
                    rows.subList(start, Math.min(rows.size(), start + 1000)).stream()
                            .map(row -> row.id)
                            .toList();
            for (TransactionLabel label : transactions.labels(ids)) {
                labels.put(label.id(), label);
            }
        }
        return rows.stream()
                .map(
                        row -> {
                            TransactionLabel label = labels.get(row.id);
                            return new TransactionView(
                                    row,
                                    label == null ? "" : label.studentName(),
                                    label == null ? "" : label.courseTitle());
                        })
                .toList();
    }

    private String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private QueryWrapper<PaymentTransaction> filter(
            Long student, String type, String keyword, LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw ApiException.bad("结束日期不可早于开始日期");
        }
        var query = new QueryWrapper<PaymentTransaction>();
        if (student != null) {
            query.eq("student_id", student);
        }
        if (type != null && !type.isBlank()) {
            if (!List.of("PAYMENT", "REFUND").contains(type)) {
                throw ApiException.bad("流水类型无效");
            }
            query.eq("type", type);
        }
        if (keyword != null && !keyword.isBlank()) {
            query.and(w -> w.like("transaction_no", keyword).or().like("order_no", keyword));
        }
        if (from != null) {
            query.ge("created_at", from.atStartOfDay());
        }
        if (to != null) {
            query.lt("created_at", to.plusDays(1).atStartOfDay());
        }
        return query;
    }

    private long invoiceCount(Long student, String status) {
        var query = new QueryWrapper<InvoiceRequest>().eq("status", status);
        if (student != null) {
            query.eq("student_id", student);
        }
        return invoices.selectCount(query);
    }
}
