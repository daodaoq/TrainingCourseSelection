package cn.xuetu.finance.dto;

import cn.xuetu.finance.entity.PaymentTransaction;

public record TransactionView(
        PaymentTransaction transaction, String studentName, String courseTitle) {}
