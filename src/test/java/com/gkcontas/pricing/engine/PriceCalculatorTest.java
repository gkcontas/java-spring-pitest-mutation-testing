package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Asserts the whole breakdown, not just the total: a total can be right while two of
 * its parts are wrong in opposite directions, and only the breakdown kills that.
 */
class PriceCalculatorTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 26);

    final PriceCalculator calculator = new PriceCalculator();

    static LineItem item(String sku, String price, int quantity, int grams) {
        return new LineItem(sku, new BigDecimal(price), quantity, grams);
    }

    static Coupon coupon(int percent, String cap, String minSubtotal) {
        return new Coupon("SAVE", percent, new BigDecimal(cap), new BigDecimal(minSubtotal),
                TODAY.plusDays(30), 100, 0);
    }

    static PriceBreakdown breakdown(String subtotal, String volume, String tier, String coupon,
                                    String shipping, String tax, String total, boolean applied) {
        return new PriceBreakdown(new BigDecimal(subtotal), new BigDecimal(volume),
                new BigDecimal(tier), new BigDecimal(coupon), new BigDecimal(shipping),
                new BigDecimal(tax), new BigDecimal(total), applied);
    }

    @Test
    void pricesEveryComponentOfAMultiLineOrder() {
        var quote = calculator.quote(
                List.of(item("A", "12.50", 20, 150), item("B", "3.99", 3, 400)),
                CustomerTier.SILVER, Optional.empty(), TODAY);

        // 261.97 gross; 5% volume on line A; 3% SILVER on 249.47; free shipping; 10% tax
        assertThat(quote).isEqualTo(
                breakdown("261.97", "12.50", "7.48", "0.00", "0.00", "24.20", "266.19", false));
    }

    @Test
    void chargesShippingByTotalWeightAcrossLinesAndQuantities() {
        var quote = calculator.quote(
                List.of(item("C", "19.90", 2, 300), item("D", "5.00", 1, 500)),
                CustomerTier.STANDARD, Optional.empty(), TODAY);

        // 2 x 300 g + 500 g = 1100 g: one started kg above the first
        assertThat(quote).isEqualTo(
                breakdown("44.80", "0.00", "0.00", "0.00", "17.50", "4.48", "66.78", false));
    }

    @Test
    void aLargerCouponReplacesTheTierDiscount() {
        var quote = calculator.quote(List.of(item("E", "100.00", 1, 100)), CustomerTier.GOLD,
                Optional.of(coupon(10, "50.00", "0.00")), TODAY);

        assertThat(quote).isEqualTo(
                breakdown("100.00", "0.00", "0.00", "10.00", "15.00", "9.00", "114.00", true));
    }

    @Test
    void onATieTheTierDiscountIsKeptAndTheCouponIsNotConsumed() {
        var quote = calculator.quote(List.of(item("E", "100.00", 1, 100)), CustomerTier.GOLD,
                Optional.of(coupon(5, "50.00", "0.00")), TODAY);

        assertThat(quote).isEqualTo(
                breakdown("100.00", "0.00", "5.00", "0.00", "15.00", "9.50", "119.50", false));
    }

    @Test
    void theCouponMinimumIsCheckedAgainstTheGrossSubtotal() {
        // 2000.00 gross, 1900.00 after volume: the minimum of 2000.00 is still met
        var quote = calculator.quote(List.of(item("F", "100.00", 20, 10)), CustomerTier.STANDARD,
                Optional.of(coupon(10, "500.00", "2000.00")), TODAY);

        assertThat(quote.couponApplied()).isTrue();
        assertThat(quote.couponDiscount()).isEqualByComparingTo("190.00");
    }

    @Test
    void taxIsRoundedHalfToEven() {
        var quote = calculator.quote(List.of(item("G", "0.25", 1, 10)), CustomerTier.STANDARD,
                Optional.empty(), TODAY);

        assertThat(quote.tax()).isEqualByComparingTo("0.02");
        assertThat(quote.total()).isEqualByComparingTo("15.27");
    }

    @ParameterizedTest
    @CsvSource({"STANDARD, 0", "SILVER, 3", "GOLD, 5"})
    void tierPercentages(CustomerTier tier, int percent) {
        assertThat(tier.getDiscountPercent()).isEqualTo(percent);
    }

    @Test
    void aRejectedCouponFailsTheQuoteWithTheReason() {
        var expired = new Coupon("OLD", 10, new BigDecimal("50.00"), BigDecimal.ZERO,
                TODAY.minusDays(1), 100, 0);

        assertThatThrownBy(() -> calculator.quote(List.of(item("E", "100.00", 1, 100)),
                CustomerTier.STANDARD, Optional.of(expired), TODAY))
                .isInstanceOfSatisfying(CouponRejectedException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("OLD");
                    assertThat(e.getReason()).isEqualTo(CouponRejection.EXPIRED);
                });
    }

    @Test
    void anEmptyOrderIsRejected() {
        assertThatThrownBy(() -> calculator.quote(List.of(), CustomerTier.STANDARD,
                Optional.empty(), TODAY))
                .hasMessage("an order needs at least one item");
    }
}
