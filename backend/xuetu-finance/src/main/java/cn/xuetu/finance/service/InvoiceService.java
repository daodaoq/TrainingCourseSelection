package cn.xuetu.finance.service;

import cn.xuetu.finance.dto.InvoiceApplyRequest;
import cn.xuetu.finance.dto.InvoiceReviewRequest;
import cn.xuetu.finance.dto.InvoiceView;
import java.util.List;

public interface InvoiceService {
    List<InvoiceView> myInvoices(long studentId);

    List<InvoiceView> adminInvoices(String status);

    InvoiceView apply(long studentId, InvoiceApplyRequest request);

    InvoiceView review(long administrator, long invoiceId, InvoiceReviewRequest request);
}
