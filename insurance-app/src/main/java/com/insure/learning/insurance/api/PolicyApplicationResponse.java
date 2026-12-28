package com.insure.learning.insurance.api;

import com.insure.learning.insurance.domain.PolicyApplication;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PolicyApplicationResponse(String applicationNo, String planCode, BigDecimal sumInsured,
        String currency, LocalDate effectiveDate, String status, Instant createdAt) {
    public static PolicyApplicationResponse from(PolicyApplication a) {
        return new PolicyApplicationResponse(a.applicationNo(), a.planCode(), a.sumInsured().amount(),
                a.sumInsured().currency().getCurrencyCode(), a.effectiveDate(), a.status().name(), a.createdAt());
    }
}
