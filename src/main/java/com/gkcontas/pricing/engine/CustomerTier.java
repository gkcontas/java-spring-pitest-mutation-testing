package com.gkcontas.pricing.engine;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CustomerTier {
    STANDARD(0),
    SILVER(3),
    GOLD(5);

    private final int discountPercent;
}
