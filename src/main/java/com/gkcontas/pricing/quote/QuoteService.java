package com.gkcontas.pricing.quote;

import com.gkcontas.pricing.coupon.CouponEntity;
import com.gkcontas.pricing.coupon.CouponRepository;
import com.gkcontas.pricing.engine.Coupon;
import com.gkcontas.pricing.engine.CouponRejectedException;
import com.gkcontas.pricing.engine.CouponRejection;
import com.gkcontas.pricing.engine.CustomerTier;
import com.gkcontas.pricing.engine.LineItem;
import com.gkcontas.pricing.engine.PriceBreakdown;
import com.gkcontas.pricing.engine.PriceCalculator;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QuoteService {

    private final PriceCalculator calculator;
    private final CouponRepository coupons;
    private final QuoteRepository quotes;
    private final Clock clock;

    @Transactional
    public QuoteEntity create(CustomerTier tier, String couponCode, List<LineItem> items) {
        Optional<Coupon> coupon = Optional.ofNullable(couponCode)
                .map(code -> coupons.findById(code)
                        .orElseThrow(() -> new UnknownCouponException(code)))
                .map(CouponEntity::toRule);

        PriceBreakdown breakdown = calculator.quote(items, tier, coupon, LocalDate.now(clock));

        // The engine judged the coupon on a snapshot. Between that read and now another
        // quote may have taken the last redemption: the conditional UPDATE is the
        // authority, and losing that race is the same answer as an exhausted coupon.
        if (breakdown.couponApplied() && coupons.redeem(couponCode) == 0) {
            throw new CouponRejectedException(couponCode, CouponRejection.EXHAUSTED);
        }
        return quotes.save(new QuoteEntity(tier, couponCode, breakdown, clock.instant()));
    }

    @Transactional(readOnly = true)
    public QuoteEntity get(UUID id) {
        return quotes.findById(id).orElseThrow(() -> new QuoteNotFoundException(id));
    }
}
