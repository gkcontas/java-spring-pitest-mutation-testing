package com.gkcontas.pricing.engine;

import java.math.BigDecimal;

/** Per line: the more units of the same SKU, the larger the percentage. */
public class VolumeDiscountPolicy {

    int percentFor(int quantity) {
        if (quantity >= 50) {
            return 10;
        }
        if (quantity >= 20) {
            return 5;
        }
        if (quantity >= 10) {
            return 2;
        }
        return 0;
    }

    BigDecimal discountFor(LineItem item) {
        return Money.percentOf(item.gross(), percentFor(item.quantity()));
    }
}
