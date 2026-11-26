package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The suite a coverage gate is happy with: every class and almost every branch is
 * executed, there are assertions, the values are realistic. It just never looks at
 * a boundary and mostly checks that "something sensible" came back.
 */
class PriceCalculatorWeakTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 26);

    final PriceCalculator calculator = new PriceCalculator();

    static LineItem item(String price, int quantity, int grams) {
        return new LineItem("SKU-1", new BigDecimal(price), quantity, grams);
    }

    static Coupon coupon(int percent, String cap, String minSubtotal, LocalDate validUntil,
                         int max, int used) {
        return new Coupon("SAVE", percent, new BigDecimal(cap), new BigDecimal(minSubtotal),
                validUntil, max, used);
    }

    @Test
    void pricesASimpleOrder() {
        var quote = calculator.quote(List.of(item("10.00", 2, 300)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);

        assertThat(quote.subtotal()).isEqualByComparingTo("20.00");
        assertThat(quote.total()).isPositive();
    }

    @Test
    void largeOrdersShipForFree() {
        var quote = calculator.quote(List.of(item("100.00", 5, 500)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);

        assertThat(quote.shipping()).isZero();
    }

    @Test
    void heavyOrdersPayMoreShipping() {
        var quote = calculator.quote(List.of(item("5.00", 2, 2_000)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);

        assertThat(quote.shipping()).isGreaterThan(ShippingPolicy.BASE_FEE);
    }

    @Test
    void volumeDiscountsApplyToBigQuantities() {
        var small = calculator.quote(List.of(item("1.00", 15, 10)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);
        var medium = calculator.quote(List.of(item("1.00", 30, 10)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);
        var large = calculator.quote(List.of(item("1.00", 80, 10)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);

        assertThat(small.volumeDiscount()).isPositive();
        assertThat(medium.volumeDiscount()).isPositive();
        assertThat(large.volumeDiscount()).isPositive();
    }

    @Test
    void goldCustomersGetADiscount() {
        var quote = calculator.quote(List.of(item("50.00", 2, 100)), CustomerTier.GOLD,
                Optional.empty(), TODAY);

        assertThat(quote.tierDiscount()).isPositive();
    }

    @Test
    void aValidCouponIsApplied() {
        var quote = calculator.quote(List.of(item("50.00", 2, 100)), CustomerTier.STANDARD,
                Optional.of(coupon(10, "50.00", "0.00", TODAY.plusDays(30), 100, 0)), TODAY);

        assertThat(quote.couponApplied()).isTrue();
        assertThat(quote.total()).isLessThan(new BigDecimal("125.00"));
    }

    @Test
    void theCouponDiscountIsCapped() {
        var quote = calculator.quote(List.of(item("500.00", 2, 100)), CustomerTier.STANDARD,
                Optional.of(coupon(50, "30.00", "0.00", TODAY.plusDays(30), 100, 0)), TODAY);

        assertThat(quote.couponDiscount()).isEqualByComparingTo("30.00");
    }

    @Test
    void theTierDiscountWinsOverASmallerCoupon() {
        var quote = calculator.quote(List.of(item("50.00", 2, 100)), CustomerTier.GOLD,
                Optional.of(coupon(1, "50.00", "0.00", TODAY.plusDays(30), 100, 0)), TODAY);

        assertThat(quote.couponApplied()).isFalse();
    }

    @Test
    void expiredCouponsAreRejected() {
        assertThatThrownBy(() -> calculator.quote(List.of(item("50.00", 2, 100)),
                CustomerTier.STANDARD,
                Optional.of(coupon(10, "50.00", "0.00", TODAY.minusDays(10), 100, 0)), TODAY))
                .isInstanceOf(CouponRejectedException.class);
    }

    @Test
    void exhaustedCouponsAreRejected() {
        assertThatThrownBy(() -> calculator.quote(List.of(item("50.00", 2, 100)),
                CustomerTier.STANDARD,
                Optional.of(coupon(10, "50.00", "0.00", TODAY.plusDays(30), 5, 9)), TODAY))
                .isInstanceOf(CouponRejectedException.class);
    }

    @Test
    void couponsWithAMinimumAreRejectedOnSmallOrders() {
        assertThatThrownBy(() -> calculator.quote(List.of(item("5.00", 1, 100)),
                CustomerTier.STANDARD,
                Optional.of(coupon(10, "50.00", "100.00", TODAY.plusDays(30), 100, 0)), TODAY))
                .isInstanceOf(CouponRejectedException.class);
    }

    @Test
    void emptyOrdersAreRejected() {
        assertThatThrownBy(() -> calculator.quote(List.of(), CustomerTier.STANDARD,
                Optional.empty(), TODAY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void invalidItemsAreRejected() {
        assertThatThrownBy(() -> item("-1.00", 1, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> item("1.00", 0, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> item("1.00", 1, -5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void everyTierHasAPercentage() {
        for (CustomerTier tier : CustomerTier.values()) {
            assertThat(tier.getDiscountPercent()).isNotNegative();
        }
    }
}
