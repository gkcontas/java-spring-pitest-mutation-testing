package com.gkcontas.pricing.web;

import com.gkcontas.pricing.coupon.CouponEntity;
import com.gkcontas.pricing.engine.CustomerTier;
import com.gkcontas.pricing.quote.QuoteEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class Responses {

    private Responses() {
    }

    public record QuoteResponse(UUID id, CustomerTier customerTier, String couponCode,
                                BigDecimal subtotal, BigDecimal volumeDiscount,
                                BigDecimal tierDiscount, BigDecimal couponDiscount,
                                BigDecimal shipping, BigDecimal tax, BigDecimal total,
                                Instant createdAt) {

        static QuoteResponse of(QuoteEntity q) {
            return new QuoteResponse(q.getId(), q.getCustomerTier(), q.getCouponCode(),
                    q.getSubtotal(), q.getVolumeDiscount(), q.getTierDiscount(),
                    q.getCouponDiscount(), q.getShipping(), q.getTax(), q.getTotal(),
                    q.getCreatedAt());
        }
    }

    public record CouponResponse(String code, int percentOff, BigDecimal maxDiscount,
                                 BigDecimal minSubtotal, LocalDate validUntil, int maxRedemptions,
                                 int redemptions) {

        static CouponResponse of(CouponEntity c) {
            return new CouponResponse(c.getCode(), c.getPercentOff(), c.getMaxDiscount(),
                    c.getMinSubtotal(), c.getValidUntil(), c.getMaxRedemptions(),
                    c.getRedemptions());
        }
    }

    public record ErrorResponse(String code, String message) {
    }
}
