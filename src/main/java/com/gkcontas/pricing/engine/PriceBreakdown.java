package com.gkcontas.pricing.engine;

import java.math.BigDecimal;

public record PriceBreakdown(
        BigDecimal subtotal,
        BigDecimal volumeDiscount,
        BigDecimal tierDiscount,
        BigDecimal couponDiscount,
        BigDecimal shipping,
        BigDecimal tax,
        BigDecimal total,
        boolean couponApplied) {
}
