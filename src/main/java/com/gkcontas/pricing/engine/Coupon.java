package com.gkcontas.pricing.engine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** A coupon as the engine sees it: no persistence, just the rules it carries. */
public record Coupon(
        String code,
        int percentOff,
        BigDecimal maxDiscount,
        BigDecimal minSubtotal,
        LocalDate validUntil,
        int maxRedemptions,
        int redemptions) {

    /** Why the coupon cannot be used for this order, or empty when it can. */
    public Optional<CouponRejection> rejectionFor(BigDecimal subtotal, LocalDate today) {
        if (today.isAfter(validUntil)) {
            return Optional.of(CouponRejection.EXPIRED);
        }
        if (redemptions >= maxRedemptions) {
            return Optional.of(CouponRejection.EXHAUSTED);
        }
        if (subtotal.compareTo(minSubtotal) < 0) {
            return Optional.of(CouponRejection.BELOW_MIN_SUBTOTAL);
        }
        return Optional.empty();
    }

    /**
     * Percentage of the amount, never above the cap. The {@code > 0} below is a
     * textbook equivalent mutant: turning it into {@code >= 0} only changes the case
     * where discount equals the cap, and then both branches return the same value.
     */
    BigDecimal discountOn(BigDecimal amount) {
        BigDecimal discount = Money.percentOf(amount, percentOff);
        if (discount.compareTo(maxDiscount) > 0) {
            discount = maxDiscount;
        }
        return discount;
    }
}
