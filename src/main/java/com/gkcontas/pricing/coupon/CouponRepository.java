package com.gkcontas.pricing.coupon;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CouponRepository extends JpaRepository<CouponEntity, String> {

    /**
     * Read-check-write would let two concurrent quotes both see "4 of 5 used" and both
     * redeem. The condition lives in the UPDATE, so the database decides: 1 row means
     * this quote got a redemption, 0 means someone else took the last one.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE coupons
               SET redemptions = redemptions + 1, version = version + 1
             WHERE code = :code AND redemptions < max_redemptions
            """, nativeQuery = true)
    int redeem(@Param("code") String code);
}
