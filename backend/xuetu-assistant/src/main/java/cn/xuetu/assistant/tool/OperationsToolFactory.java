package cn.xuetu.assistant.tool;

import cn.xuetu.assessment.service.ExamService;
import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.catalog.service.CatalogService;
import cn.xuetu.common.contract.CouponPolicy;
import cn.xuetu.finance.service.FinanceService;
import cn.xuetu.finance.service.InvoiceService;
import cn.xuetu.marketing.service.MarketingService;
import org.springframework.stereotype.Component;

@Component
public class OperationsToolFactory {
    private final ActionRegistry registry;
    private final CatalogService catalog;
    private final ExamService exams;
    private final MarketingService marketing;
    private final CouponPolicy coupons;
    private final FinanceService finance;
    private final InvoiceService invoices;

    public OperationsToolFactory(
            ActionRegistry registry,
            CatalogService catalog,
            ExamService exams,
            MarketingService marketing,
            CouponPolicy coupons,
            FinanceService finance,
            InvoiceService invoices) {
        this.registry = registry;
        this.catalog = catalog;
        this.exams = exams;
        this.marketing = marketing;
        this.coupons = coupons;
        this.finance = finance;
        this.invoices = invoices;
    }

    public OperationsTools create(long student, BusinessTools parent) {
        return new OperationsTools(
                student, parent, registry, catalog, exams, marketing, coupons, finance, invoices);
    }
}
