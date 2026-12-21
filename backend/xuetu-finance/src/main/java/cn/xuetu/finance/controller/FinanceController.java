package cn.xuetu.finance.controller;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.finance.application.FinanceFacade;
import cn.xuetu.finance.dto.InvoiceApplyRequest;
import cn.xuetu.finance.dto.InvoiceView;
import cn.xuetu.finance.dto.StudentFinanceOverview;
import cn.xuetu.finance.dto.TransactionView;
import cn.xuetu.finance.service.FinanceService;
import cn.xuetu.finance.service.InvoiceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {
    private final FinanceFacade facade;
    private final FinanceService finance;
    private final InvoiceService invoices;

    public FinanceController(
            FinanceFacade facade, FinanceService finance, InvoiceService invoices) {
        this.facade = facade;
        this.finance = finance;
        this.invoices = invoices;
    }

    @GetMapping("/overview")
    public StudentFinanceOverview overview(@RequestAttribute("studentId") long student) {
        return facade.overview(student);
    }

    @GetMapping("/transactions")
    public PageResult<TransactionView> transactions(
            @RequestAttribute("studentId") long student,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate to,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return finance.transactions(student, type, keyword, from, to, new PageQuery(page, size));
    }

    @GetMapping("/invoices")
    public List<InvoiceView> invoices(@RequestAttribute("studentId") long student) {
        return invoices.myInvoices(student);
    }

    @PostMapping("/invoices")
    public ResponseEntity<InvoiceView> apply(
            @RequestAttribute("studentId") long student,
            @Valid @RequestBody InvoiceApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoices.apply(student, request));
    }
}
