package com.gkcontas.pricing.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void roundsHalfToEven() {
        assertThat(Money.cents(new BigDecimal("0.125"))).isEqualTo(new BigDecimal("0.12"));
        assertThat(Money.cents(new BigDecimal("0.135"))).isEqualTo(new BigDecimal("0.14"));
    }

    @Test
    void percentOfIsRoundedToCents() {
        assertThat(Money.percentOf(new BigDecimal("249.47"), 3)).isEqualTo(new BigDecimal("7.48"));
        assertThat(Money.percentOf(new BigDecimal("100.00"), 0)).isEqualTo(new BigDecimal("0.00"));
    }
}
