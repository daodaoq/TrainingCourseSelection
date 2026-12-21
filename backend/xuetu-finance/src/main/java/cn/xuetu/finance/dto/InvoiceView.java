package cn.xuetu.finance.dto;

import cn.xuetu.finance.entity.InvoiceEvent;
import cn.xuetu.finance.entity.InvoiceRequest;
import java.util.List;

public record InvoiceView(
        InvoiceRequest invoice,
        String studentName,
        String orderNo,
        String courseTitle,
        List<InvoiceEvent> events) {}
