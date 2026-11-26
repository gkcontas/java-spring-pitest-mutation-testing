package com.gkcontas.pricing.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.gkcontas.pricing.IntegrationTestBase;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class QuoteApiIntegrationTest extends IntegrationTestBase {

    static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    TestRestTemplate rest;

    String coupon(int percent, String cap, String minSubtotal, LocalDate validUntil, int max) {
        String code = "IT-" + SEQ.incrementAndGet();
        var created = rest.postForEntity("/coupons", Map.of(
                "code", code, "percentOff", percent, "maxDiscount", cap,
                "minSubtotal", minSubtotal, "validUntil", validUntil.toString(),
                "maxRedemptions", max), Map.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return code;
    }

    ResponseEntity<Map> quote(String tier, String couponCode, Map<String, Object> item) {
        var body = new java.util.HashMap<String, Object>();
        body.put("customerTier", tier);
        body.put("couponCode", couponCode);
        body.put("items", List.of(item));
        return rest.postForEntity("/quotes", body, Map.class);
    }

    static Map<String, Object> item(String price, int quantity, int grams) {
        return Map.of("sku", "SKU-1", "unitPrice", price, "quantity", quantity, "weightGrams", grams);
    }

    int redemptions(String code) {
        return (Integer) rest.getForObject("/coupons/" + code, Map.class).get("redemptions");
    }

    @Test
    void anAppliedCouponIsRedeemedAndTheQuoteIsStored() {
        String code = coupon(10, "50.00", "0.00", LocalDate.now().plusDays(10), 5);

        var created = quote("GOLD", code, item("100.00", 1, 100));

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody())
                .containsEntry("couponCode", code)
                .containsEntry("couponDiscount", 10.0)
                .containsEntry("tierDiscount", 0.0)
                .containsEntry("total", 114.0);
        assertThat(redemptions(code)).isEqualTo(1);

        var fetched = rest.getForObject(created.getHeaders().getLocation(), Map.class);
        assertThat(fetched).containsEntry("id", created.getBody().get("id"))
                .containsEntry("total", 114.0);
    }

    @Test
    void aCouponThatLosesToTheTierDiscountIsNotConsumed() {
        String code = coupon(5, "50.00", "0.00", LocalDate.now().plusDays(10), 5);

        var created = quote("GOLD", code, item("100.00", 1, 100));

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).containsEntry("couponCode", null)
                .containsEntry("tierDiscount", 5.0);
        assertThat(redemptions(code)).isZero();
    }

    @Test
    void rejectedCouponsAnswer422WithTheReason() {
        String expired = coupon(10, "50.00", "0.00", LocalDate.now().minusDays(1), 5);
        String minimum = coupon(10, "50.00", "500.00", LocalDate.now().plusDays(10), 5);

        var e1 = quote("STANDARD", expired, item("100.00", 1, 100));
        var e2 = quote("STANDARD", minimum, item("100.00", 1, 100));
        var e3 = quote("STANDARD", "NOPE", item("100.00", 1, 100));

        assertThat(e1.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(e1.getBody()).containsEntry("code", "COUPON_EXPIRED");
        assertThat(e2.getBody()).containsEntry("code", "COUPON_BELOW_MIN_SUBTOTAL");
        assertThat(e3.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(e3.getBody()).containsEntry("code", "COUPON_UNKNOWN");
        assertThat(redemptions(expired)).isZero();
    }

    @Test
    void invalidRequestsAnswer400WithExplicitEnglishMessages() {
        var invalid = quote(null, null, item("-1.00", 0, 10));

        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invalid.getBody()).containsEntry("code", "VALIDATION_FAILED")
                .containsEntry("message", "customerTier: customerTier is required; "
                        + "items[0].quantity: quantity must be at least 1; "
                        + "items[0].unitPrice: unitPrice must not be negative");
    }

    // Asserting the status alone let a handler that returned no body at all pass.
    @Test
    void unknownQuotesAndCouponsAnswer404WithACode() {
        var quote = rest.getForEntity("/quotes/" + UUID.randomUUID(), Map.class);
        var coupon = rest.getForEntity("/coupons/NOPE", Map.class);

        assertThat(quote.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(quote.getBody()).containsEntry("code", "NOT_FOUND");
        assertThat(coupon.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(coupon.getBody()).containsEntry("code", "NOT_FOUND")
                .containsEntry("message", "coupon NOPE does not exist");
    }

    @Test
    void malformedJsonAnswers400() {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        var response = rest.postForEntity("/quotes",
                new HttpEntity<>("{\"customerTier\": \"PLATINUM\"", headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("code", "BAD_REQUEST");
    }

    @Test
    void duplicateCouponsAnswer409() {
        String code = coupon(10, "50.00", "0.00", LocalDate.now().plusDays(10), 5);

        var again = rest.postForEntity("/coupons", Map.of(
                "code", code, "percentOff", 10, "maxDiscount", "50.00", "minSubtotal", "0.00",
                "validUntil", LocalDate.now().plusDays(10).toString(), "maxRedemptions", 5), Map.class);

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(again.getBody()).containsEntry("code", "COUPON_ALREADY_EXISTS");
    }
}
