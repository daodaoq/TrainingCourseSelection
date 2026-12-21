package cn.xuetu.finance.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.finance.dto.DailyFinance;
import cn.xuetu.finance.dto.FinanceSummary;
import cn.xuetu.finance.dto.InvoiceReviewRequest;
import cn.xuetu.finance.dto.InvoiceView;
import cn.xuetu.finance.dto.TransactionView;
import cn.xuetu.finance.service.FinanceService;
import cn.xuetu.finance.service.InvoiceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/finance")
public class AdminFinanceController {
    private final FinanceService finance;
    private final InvoiceService invoices;

    public AdminFinanceController(FinanceService finance, InvoiceService invoices) {
        this.finance = finance;
        this.invoices = invoices;
    }

    @GetMapping("/summary")
    public FinanceSummary summary() {
        return finance.summary(null);
    }

    @GetMapping("/daily")
    public List<DailyFinance> daily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate to) {
        return finance.daily(from, to);
    }

    @GetMapping("/transactions")
    public PageResult<TransactionView> transactions(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate to,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return finance.transactions(null, type, keyword, from, to, new PageQuery(page, size));
    }

    @GetMapping("/transactions/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate to,
            @RequestParam(required = false) String type) {
        byte[] csv = finance.csv(from, to, type);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=xuetu-transactions.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv);
    }

    @GetMapping("/invoices")
    public List<InvoiceView> invoices(@RequestParam(required = false) String status) {
        return invoices.adminInvoices(status);
    }

    @PostMapping("/invoices/{id}/review")
    public InvoiceView review(
            @RequestAttribute("studentId") long admin,
            @PathVariable long id,
            @Valid @RequestBody InvoiceReviewRequest request) {
        return invoices.review(admin, id, request);
    }
}
