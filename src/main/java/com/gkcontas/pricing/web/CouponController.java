package com.gkcontas.pricing.web;

import com.gkcontas.pricing.coupon.CouponService;
import com.gkcontas.pricing.web.CouponRequests.CreateCoupon;
import com.gkcontas.pricing.web.Responses.CouponResponse;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/coupons")
@RequiredArgsConstructor
class CouponController {

    private final CouponService coupons;

    @PostMapping
    ResponseEntity<CouponResponse> create(@Valid @RequestBody CreateCoupon r) {
        var coupon = coupons.create(r.code(), r.percentOff(), r.maxDiscount(), r.minSubtotal(),
                r.validUntil(), r.maxRedemptions());
        return ResponseEntity.created(URI.create("/coupons/" + coupon.getCode()))
                .body(CouponResponse.of(coupon));
    }

    @GetMapping("/{code}")
    CouponResponse get(@PathVariable String code) {
        return CouponResponse.of(coupons.get(code));
    }
}
