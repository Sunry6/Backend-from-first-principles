package com.insure.learning.insurance.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** 教学假设：合成险种与申请人编码；生效日按 Asia/Shanghai 业务日期理解。 */
public record PolicyApplicationRequest(@NotBlank String planCode,
        @NotNull @DecimalMin("10000.00") @Digits(integer = 16, fraction = 2) BigDecimal sumInsured,
        @NotNull LocalDate effectiveDate, @NotBlank String applicantCode) {}
