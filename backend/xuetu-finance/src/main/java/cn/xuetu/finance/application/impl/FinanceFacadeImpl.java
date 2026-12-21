package cn.xuetu.finance.application.impl;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.enrollment.service.EnrollmentService;
import cn.xuetu.finance.application.FinanceFacade;
import cn.xuetu.finance.dto.StudentFinanceOverview;
import cn.xuetu.finance.service.FinanceService;
import cn.xuetu.finance.service.InvoiceService;
import org.springframework.stereotype.Component;

@Component
public class FinanceFacadeImpl implements FinanceFacade {
    private final FinanceService finance;
    private final InvoiceService invoices;
    private final EnrollmentService orders;

    public FinanceFacadeImpl(
            FinanceService finance, InvoiceService invoices, EnrollmentService orders) {
        this.finance = finance;
        this.invoices = invoices;
        this.orders = orders;
    }

    @Override
    public StudentFinanceOverview overview(long studentId) {
        var uploaded = invoices.myInvoices(studentId);
        var eligible =
                orders.list(studentId, "PAID").stream()
                        .filter(
                                o ->
                                        uploaded.stream()
                                                .noneMatch(
                                                        i ->
                                                                i.invoice().orderId.equals(o.id())
                                                                        && !"REJECTED"
                                                                                .equals(
                                                                                        i.invoice()
                                                                                                .status)))
                        .toList();
        return new StudentFinanceOverview(
                finance.summary(studentId),
                finance.transactions(studentId, null, null, null, null, new PageQuery(1, 20)),
                uploaded,
                eligible);
    }
}
