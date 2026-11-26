package com.gkcontas.pricing.quote;

import lombok.Getter;

@Getter
public class UnknownCouponException extends RuntimeException {

    private final String code;

    public UnknownCouponException(String code) {
        super("coupon " + code + " does not exist");
        this.code = code;
    }
}
