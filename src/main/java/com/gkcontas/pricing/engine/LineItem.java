package com.gkcontas.pricing.engine;

import java.math.BigDecimal;
import java.util.Objects;

public record LineItem(String sku, BigDecimal unitPrice, int quantity, int weightGrams) {

    public LineItem {
        Objects.requireNonNull(sku, "sku is required");
        Objects.requireNonNull(unitPrice, "unitPrice is required");
        if (unitPrice.signum() < 0) {
            throw new IllegalArgumentException("unitPrice must not be negative");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1");
        }
        if (weightGrams < 0) {
            throw new IllegalArgumentException("weightGrams must not be negative");
        }
    }

    BigDecimal gross() {
        return Money.cents(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    long totalWeightGrams() {
        return (long) weightGrams * quantity;
    }
}
