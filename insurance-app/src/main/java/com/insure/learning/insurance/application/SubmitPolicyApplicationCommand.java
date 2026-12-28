package com.insure.learning.insurance.application;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 教学假设：无真实个人资料；币种在本章固定为 CNY。 */
public record SubmitPolicyApplicationCommand(String planCode, BigDecimal sumInsured,
                                            LocalDate effectiveDate, String applicantCode) {}
