package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class LineItemTest {

    @Test
    void theSmallestValidValuesAreAccepted() {
        var item = new LineItem("FREEBIE", BigDecimal.ZERO, 1, 0);

        assertThat(item.gross()).isEqualByComparingTo("0.00");
        assertThat(item.totalWeightGrams()).isZero();
    }

    @Test
    void justBelowEachLimitIsRejected() {
        assertThatThrownBy(() -> new LineItem("X", new BigDecimal("-0.01"), 1, 0))
                .hasMessage("unitPrice must not be negative");
        assertThatThrownBy(() -> new LineItem("X", BigDecimal.ONE, 0, 0))
                .hasMessage("quantity must be at least 1");
        assertThatThrownBy(() -> new LineItem("X", BigDecimal.ONE, 1, -1))
                .hasMessage("weightGrams must not be negative");
    }

    @Test
    void grossAndWeightScaleWithQuantity() {
        var item = new LineItem("X", new BigDecimal("3.99"), 3, 400);

        assertThat(item.gross()).isEqualByComparingTo("11.97");
        assertThat(item.totalWeightGrams()).isEqualTo(1_200);
    }

    @Test
    void weightDoesNotOverflowOnLargeQuantities() {
        var item = new LineItem("PALLET", BigDecimal.ONE, 100_000, 50_000);

        assertThat(item.totalWeightGrams()).isEqualTo(5_000_000_000L);
    }
}
