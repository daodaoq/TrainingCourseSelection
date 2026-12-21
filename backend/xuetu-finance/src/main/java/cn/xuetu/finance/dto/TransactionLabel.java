package cn.xuetu.finance.dto;

/** The labels needed by a financial list or export, without loading an entire enrollment order. */
public record TransactionLabel(Long id, String studentName, String courseTitle) {}
