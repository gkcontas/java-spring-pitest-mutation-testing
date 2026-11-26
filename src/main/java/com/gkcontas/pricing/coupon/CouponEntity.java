package com.gkcontas.pricing.coupon;

import com.gkcontas.pricing.engine.Coupon;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "coupons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CouponEntity {

    @Id
    private String code;

    @Column(name = "percent_off")
    private int percentOff;

    @Column(name = "max_discount")
    private BigDecimal maxDiscount;

    @Column(name = "min_subtotal")
    private BigDecimal minSubtotal;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(name = "max_redemptions")
    private int maxRedemptions;

    private int redemptions;

    @Version
    private long version;

    public CouponEntity(String code, int percentOff, BigDecimal maxDiscount, BigDecimal minSubtotal,
                        LocalDate validUntil, int maxRedemptions) {
        this.code = code;
        this.percentOff = percentOff;
        this.maxDiscount = maxDiscount;
        this.minSubtotal = minSubtotal;
        this.validUntil = validUntil;
        this.maxRedemptions = maxRedemptions;
    }

    public Coupon toRule() {
        return new Coupon(code, percentOff, maxDiscount, minSubtotal, validUntil, maxRedemptions,
                redemptions);
    }
}
