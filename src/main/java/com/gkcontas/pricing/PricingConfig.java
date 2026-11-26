package com.gkcontas.pricing;

import com.gkcontas.pricing.engine.PriceCalculator;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The engine stays framework-free; Spring only wires it. */
@Configuration
class PricingConfig {

    @Bean
    PriceCalculator priceCalculator() {
        return new PriceCalculator();
    }

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
