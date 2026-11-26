package com.gkcontas.pricing.quote;

import com.gkcontas.pricing.engine.CustomerTier;
import com.gkcontas.pricing.engine.PriceBreakdown;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "quotes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuoteEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_tier")
    private CustomerTier customerTier;

    @Column(name = "coupon_code")
    private String couponCode;

    private BigDecimal subtotal;

    @Column(name = "volume_discount")
    private BigDecimal volumeDiscount;

    @Column(name = "tier_discount")
    private BigDecimal tierDiscount;

    @Column(name = "coupon_discount")
    private BigDecimal couponDiscount;

    private BigDecimal shipping;
    private BigDecimal tax;
    private BigDecimal total;

    @Column(name = "created_at")
    private Instant createdAt;

    /** couponCode is only stored when the coupon was actually applied (and redeemed). */
    public QuoteEntity(CustomerTier tier, String couponCode, PriceBreakdown breakdown, Instant now) {
        this.id = UUID.randomUUID();
        this.customerTier = tier;
        this.couponCode = breakdown.couponApplied() ? couponCode : null;
        this.subtotal = breakdown.subtotal();
        this.volumeDiscount = breakdown.volumeDiscount();
        this.tierDiscount = breakdown.tierDiscount();
        this.couponDiscount = breakdown.couponDiscount();
        this.shipping = breakdown.shipping();
        this.tax = breakdown.tax();
        this.total = breakdown.total();
        this.createdAt = now;
    }
}
