package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CouponTest {

    static final LocalDate VALID_UNTIL = LocalDate.of(2026, 12, 31);

    static Coupon coupon(int maxRedemptions, int redemptions) {
        return new Coupon("SAVE10", 10, new BigDecimal("20.00"), new BigDecimal("100.00"),
                VALID_UNTIL, maxRedemptions, redemptions);
    }

    @Test
    void isValidOnItsLastDayAndExpiredTheDayAfter() {
        var c = coupon(5, 0);
        var subtotal = new BigDecimal("150.00");

        assertThat(c.rejectionFor(subtotal, VALID_UNTIL)).isEmpty();
        assertThat(c.rejectionFor(subtotal, VALID_UNTIL.plusDays(1))).contains(CouponRejection.EXPIRED);
    }

    @Test
    void theLastRedemptionIsStillAllowed() {
        var subtotal = new BigDecimal("150.00");

        assertThat(coupon(5, 4).rejectionFor(subtotal, VALID_UNTIL)).isEmpty();
        assertThat(coupon(5, 5).rejectionFor(subtotal, VALID_UNTIL)).contains(CouponRejection.EXHAUSTED);
    }

    @Test
    void theMinimumSubtotalIsInclusive() {
        var c = coupon(5, 0);

        assertThat(c.rejectionFor(new BigDecimal("100.00"), VALID_UNTIL)).isEmpty();
        assertThat(c.rejectionFor(new BigDecimal("99.99"), VALID_UNTIL))
                .contains(CouponRejection.BELOW_MIN_SUBTOTAL);
    }

    @Test
    void expiryIsCheckedBeforeExhaustion() {
        assertThat(coupon(5, 5).rejectionFor(new BigDecimal("1.00"), VALID_UNTIL.plusDays(1)))
                .contains(CouponRejection.EXPIRED);
    }

    @Test
    void discountIsThePercentageUpToTheCap() {
        var c = coupon(5, 0);

        assertThat(c.discountOn(new BigDecimal("150.00"))).isEqualByComparingTo("15.00");
        assertThat(c.discountOn(new BigDecimal("200.00"))).isEqualByComparingTo("20.00");
        assertThat(c.discountOn(new BigDecimal("1000.00"))).isEqualByComparingTo("20.00");
    }
}
