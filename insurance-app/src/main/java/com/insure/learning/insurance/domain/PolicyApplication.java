package com.insure.learning.insurance.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** 教学假设：合成申请人编码代替真实身份资料，保额最低 10000.00。 */
public record PolicyApplication(String applicationNo, String planCode, Money sumInsured,
                                LocalDate effectiveDate, String applicantCode,
                                ApplicationStatus status, Instant createdAt) {
    public PolicyApplication {
        if (applicationNo == null || applicationNo.isBlank() || planCode == null || planCode.isBlank()
                || applicantCode == null || applicantCode.isBlank()) {
            throw new IllegalArgumentException("业务编号、险种与合成申请人编码不能为空");
        }
        Objects.requireNonNull(sumInsured, "sumInsured");
        Objects.requireNonNull(effectiveDate, "effectiveDate");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (sumInsured.amount().compareTo(new BigDecimal("10000.00")) < 0) {
            throw new IllegalArgumentException("保额低于教学最低限额");
        }
    }
}
