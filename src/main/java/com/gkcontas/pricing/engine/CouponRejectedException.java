package com.gkcontas.pricing.engine;

import lombok.Getter;

@Getter
public class CouponRejectedException extends RuntimeException {

    private final String code;
    private final CouponRejection reason;

    public CouponRejectedException(String code, CouponRejection reason) {
        super("coupon " + code + " rejected: " + reason);
        this.code = code;
        this.reason = reason;
    }
}
