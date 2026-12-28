package com.insure.learning.insurance.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/** 教学假设：只处理两位小数货币；不支持隐式丢失精度。 */
public record Money(BigDecimal amount, Currency currency) {
    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (amount.signum() < 0 || amount.scale() > 2) {
            throw new IllegalArgumentException("金额必须非负且小数位不超过两位");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }
}
