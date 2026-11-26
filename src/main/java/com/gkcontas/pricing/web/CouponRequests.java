package com.gkcontas.pricing.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class CouponRequests {

    private CouponRequests() {
    }

    public record CreateCoupon(
            @NotBlank(message = "code is required")
            @Pattern(regexp = "[A-Z0-9-]{3,32}", message = "code must be 3 to 32 of A-Z, 0-9 or -")
            String code,
            @Min(value = 1, message = "percentOff must be at least 1")
            @Max(value = 100, message = "percentOff must be at most 100") int percentOff,
            @NotNull(message = "maxDiscount is required")
            @DecimalMin(value = "0.01", message = "maxDiscount must be positive")
            @Digits(integer = 10, fraction = 2, message = "maxDiscount must have at most 2 decimals")
            BigDecimal maxDiscount,
            @NotNull(message = "minSubtotal is required")
            @DecimalMin(value = "0.00", message = "minSubtotal must not be negative")
            @Digits(integer = 10, fraction = 2, message = "minSubtotal must have at most 2 decimals")
            BigDecimal minSubtotal,
            @NotNull(message = "validUntil is required") LocalDate validUntil,
            @Min(value = 1, message = "maxRedemptions must be at least 1") int maxRedemptions) {
    }
}
