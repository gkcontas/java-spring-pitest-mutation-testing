package com.gkcontas.pricing.web;

import com.gkcontas.pricing.engine.CustomerTier;
import com.gkcontas.pricing.engine.LineItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class QuoteRequests {

    private QuoteRequests() {
    }

    public record CreateQuote(
            @NotNull(message = "customerTier is required") CustomerTier customerTier,
            @Size(max = 32, message = "couponCode must have at most 32 characters") String couponCode,
            @NotEmpty(message = "items must not be empty")
            @Size(max = 100, message = "items must have at most 100 entries")
            List<@Valid @NotNull(message = "item must not be null") Item> items) {
    }

    public record Item(
            @NotBlank(message = "sku is required") String sku,
            @NotNull(message = "unitPrice is required")
            @DecimalMin(value = "0.00", message = "unitPrice must not be negative")
            @Digits(integer = 10, fraction = 2, message = "unitPrice must have at most 2 decimals")
            BigDecimal unitPrice,
            @Min(value = 1, message = "quantity must be at least 1")
            @Max(value = 100_000, message = "quantity must be at most 100000") int quantity,
            @Min(value = 0, message = "weightGrams must not be negative") int weightGrams) {

        LineItem toLineItem() {
            return new LineItem(sku, unitPrice, quantity, weightGrams);
        }
    }
}
