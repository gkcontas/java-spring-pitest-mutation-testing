package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShippingPolicyTest {

    final ShippingPolicy policy = new ShippingPolicy();

    @ParameterizedTest(name = "goods {0} -> shipping {1}")
    @CsvSource({
        "0.00, 15.00",
        "199.99, 15.00",
        "200.00, 0.00",
        "200.01, 0.00"
    })
    void shippingIsFreeFromTheThresholdInclusive(String goods, String expected) {
        assertThat(policy.shippingFor(new BigDecimal(goods), 500)).isEqualByComparingTo(expected);
    }

    // Every started kilogram above the first one is charged: 1000 g and 1001 g sit on
    // either side of the first boundary, 2000 g and 2001 g of the second.
    @ParameterizedTest(name = "{0} g -> {1}")
    @CsvSource({
        "0, 15.00",
        "999, 15.00",
        "1000, 15.00",
        "1001, 17.50",
        "2000, 17.50",
        "2001, 20.00",
        "10500, 40.00"
    })
    void eachStartedKilogramAboveTheFirstAddsAFee(long grams, String expected) {
        assertThat(policy.shippingFor(new BigDecimal("50.00"), grams)).isEqualByComparingTo(expected);
    }
}
