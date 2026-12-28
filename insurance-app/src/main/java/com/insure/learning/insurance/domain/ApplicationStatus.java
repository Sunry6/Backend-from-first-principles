package com.insure.learning.insurance.domain;

/** 教学假设：本章仅创建 DRAFT，其余状态的迁移规则留给后续章节。 */
public enum ApplicationStatus {
    DRAFT, VALIDATED, AUTO_UNDERWRITING, MANUAL_UNDERWRITING, PENDING_PAYMENT, ISSUED, DECLINED, WITHDRAWN
}
