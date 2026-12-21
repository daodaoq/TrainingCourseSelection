package cn.xuetu.teaching.dto;

import cn.xuetu.teaching.entity.Certificate;

public record CertificateEligibility(boolean eligible, String reason, Certificate certificate) {}
