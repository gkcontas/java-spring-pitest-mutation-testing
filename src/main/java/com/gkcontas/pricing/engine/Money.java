package com.gkcontas.pricing.engine;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money is always rounded to cents with banker's rounding, once, at each step. */
final class Money {

    static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private Money() {
    }

    static BigDecimal cents(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_EVEN);
    }

    static BigDecimal percentOf(BigDecimal amount, int percent) {
        return cents(amount.multiply(BigDecimal.valueOf(percent)).movePointLeft(2));
    }
}
