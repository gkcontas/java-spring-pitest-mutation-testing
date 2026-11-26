package com.gkcontas.pricing.coupon;

public class CouponAlreadyExistsException extends RuntimeException {

    public CouponAlreadyExistsException(String code) {
        super("coupon " + code + " already exists");
    }
}
