package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VolumeDiscountPolicyTest {

    final VolumeDiscountPolicy policy = new VolumeDiscountPolicy();

    // Both sides of every threshold: a value in the middle of a band kills nothing
    // that ">=" -> ">" could change.
    @ParameterizedTest(name = "{0} units -> {1}%")
    @CsvSource({
        "1, 0", "9, 0",
        "10, 2", "19, 2",
        "20, 5", "49, 5",
        "50, 10", "500, 10"
    })
    void percentageChangesExactlyAtEachThreshold(int quantity, int expectedPercent) {
        assertThat(policy.percentFor(quantity)).isEqualTo(expectedPercent);
    }

    @Test
    void discountIsThePercentageOfTheLineGross() {
        var line = new LineItem("SKU", new BigDecimal("12.50"), 20, 0);

        assertThat(policy.discountFor(line)).isEqualByComparingTo("12.50");
    }
}
