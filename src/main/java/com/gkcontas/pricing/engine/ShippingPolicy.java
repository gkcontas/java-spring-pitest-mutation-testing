package com.gkcontas.pricing.engine;

import java.math.BigDecimal;

/** Free above a threshold; otherwise a base fee for the first kg plus a fee per started kg. */
public class ShippingPolicy {

    static final BigDecimal FREE_SHIPPING_FROM = new BigDecimal("200.00");
    static final BigDecimal BASE_FEE = new BigDecimal("15.00");
    static final BigDecimal FEE_PER_EXTRA_KG = new BigDecimal("2.50");
    static final long INCLUDED_GRAMS = 1_000;

    BigDecimal shippingFor(BigDecimal goods, long weightGrams) {
        if (goods.compareTo(FREE_SHIPPING_FROM) >= 0) {
            return Money.ZERO;
        }
        // A started kg above the first one is charged. ceilDiv of a non-positive excess
        // is <= 0, clamped to 0: no separate "up to 1 kg" branch is needed. (There was
        // one; PIT showed that removing it changed nothing for any valid weight.)
        long extraKg = Math.max(0, Math.ceilDiv(weightGrams - INCLUDED_GRAMS, 1000));
        return BASE_FEE.add(FEE_PER_EXTRA_KG.multiply(BigDecimal.valueOf(extraKg)));
    }
}
