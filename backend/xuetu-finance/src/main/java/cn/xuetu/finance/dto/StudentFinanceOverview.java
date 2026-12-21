package cn.xuetu.finance.dto;

import cn.xuetu.common.dto.PageResult;
import cn.xuetu.enrollment.dto.OrderView;
import java.util.List;

public record StudentFinanceOverview(
        FinanceSummary summary,
        PageResult<TransactionView> transactions,
        List<InvoiceView> invoices,
        List<OrderView> eligibleOrders) {}
