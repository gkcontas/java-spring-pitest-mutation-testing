package com.gkcontas.pricing.coupon;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository coupons;

    @Transactional
    public CouponEntity create(String code, int percentOff, BigDecimal maxDiscount,
                               BigDecimal minSubtotal, LocalDate validUntil, int maxRedemptions) {
        if (coupons.existsById(code)) {
            throw new CouponAlreadyExistsException(code);
        }
        return coupons.save(new CouponEntity(code, percentOff, maxDiscount, minSubtotal, validUntil,
                maxRedemptions));
    }

    @Transactional(readOnly = true)
    public CouponEntity get(String code) {
        return coupons.findById(code).orElseThrow(() -> new CouponNotFoundException(code));
    }
}
