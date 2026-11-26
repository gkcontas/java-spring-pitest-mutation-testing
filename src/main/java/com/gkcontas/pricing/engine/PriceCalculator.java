package com.gkcontas.pricing.engine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/**
 * Prices an order. Order of operations: per-line volume discount, then either the
 * tier discount or the coupon (they do not stack: the larger wins, a tie keeps the
 * tier discount and leaves the coupon unused), then shipping on the discounted goods,
 * then tax on the discounted goods only.
 */
@RequiredArgsConstructor
public class PriceCalculator {

    static final int TAX_PERCENT = 10;

    private final VolumeDiscountPolicy volumeDiscounts;
    private final ShippingPolicy shipping;

    public PriceCalculator() {
        this(new VolumeDiscountPolicy(), new ShippingPolicy());
    }

    public PriceBreakdown quote(List<LineItem> items, CustomerTier tier, Optional<Coupon> coupon,
                                LocalDate today) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one item");
        }

        BigDecimal subtotal = Money.ZERO;
        BigDecimal volumeDiscount = Money.ZERO;
        long weightGrams = 0;
        for (LineItem item : items) {
            subtotal = subtotal.add(item.gross());
            volumeDiscount = volumeDiscount.add(volumeDiscounts.discountFor(item));
            weightGrams += item.totalWeightGrams();
        }

        BigDecimal afterVolume = subtotal.subtract(volumeDiscount);
        BigDecimal tierDiscount = Money.percentOf(afterVolume, tier.getDiscountPercent());
        BigDecimal couponDiscount = Money.ZERO;
        boolean couponApplied = false;

        if (coupon.isPresent()) {
            Coupon c = coupon.get();
            Optional<CouponRejection> rejection = c.rejectionFor(subtotal, today);
            if (rejection.isPresent()) {
                throw new CouponRejectedException(c.code(), rejection.get());
            }
            BigDecimal candidate = c.discountOn(afterVolume);
            if (candidate.compareTo(tierDiscount) > 0) {
                couponDiscount = candidate;
                tierDiscount = Money.ZERO;
                couponApplied = true;
            }
        }

        BigDecimal goods = afterVolume.subtract(tierDiscount).subtract(couponDiscount);
        BigDecimal shippingFee = shipping.shippingFor(goods, weightGrams);
        BigDecimal tax = Money.percentOf(goods, TAX_PERCENT);
        BigDecimal total = goods.add(shippingFee).add(tax);

        return new PriceBreakdown(subtotal, volumeDiscount, tierDiscount, couponDiscount,
                shippingFee, tax, total, couponApplied);
    }
}
