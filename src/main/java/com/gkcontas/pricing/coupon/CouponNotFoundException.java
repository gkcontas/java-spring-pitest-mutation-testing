package com.gkcontas.pricing.coupon;

public class CouponNotFoundException extends RuntimeException {

    public CouponNotFoundException(String code) {
        super("coupon " + code + " does not exist");
    }
}
