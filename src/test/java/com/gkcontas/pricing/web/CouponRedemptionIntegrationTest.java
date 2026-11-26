package com.gkcontas.pricing.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.gkcontas.pricing.IntegrationTestBase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

/**
 * Twenty quotes race for a coupon with three redemptions left. Every one of them reads
 * "0 of 3 used" before any of them writes; only the conditional UPDATE keeps the count
 * honest.
 */
class CouponRedemptionIntegrationTest extends IntegrationTestBase {

    @Autowired
    TestRestTemplate rest;

    @Test
    void concurrentQuotesNeverRedeemMoreThanTheLimit() throws Exception {
        rest.postForEntity("/coupons", Map.of(
                "code", "RACE-3", "percentOff", 10, "maxDiscount", "50.00", "minSubtotal", "0.00",
                "validUntil", LocalDate.now().plusDays(10).toString(), "maxRedemptions", 3), Map.class);
        var body = Map.of("customerTier", "STANDARD", "couponCode", "RACE-3", "items",
                List.of(Map.of("sku", "S", "unitPrice", "100.00", "quantity", 1, "weightGrams", 10)));

        int clients = 20;
        var start = new CountDownLatch(1);
        List<Future<ResponseEntity<Map>>> results = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(clients)) {
            for (int i = 0; i < clients; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return rest.postForEntity("/quotes", body, Map.class);
                }));
            }
            start.countDown();
        }

        int created = 0;
        int exhausted = 0;
        for (var r : results) {
            var response = r.get();
            if (response.getStatusCode().value() == 201) {
                created++;
            } else if ("COUPON_EXHAUSTED".equals(response.getBody().get("code"))) {
                exhausted++;
            }
        }
        assertThat(created).isEqualTo(3);
        assertThat(exhausted).isEqualTo(clients - 3);
        assertThat(rest.getForObject("/coupons/RACE-3", Map.class)).containsEntry("redemptions", 3);
    }
}
