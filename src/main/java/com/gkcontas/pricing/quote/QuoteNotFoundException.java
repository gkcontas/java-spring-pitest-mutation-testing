package com.gkcontas.pricing.quote;

import java.util.UUID;

public class QuoteNotFoundException extends RuntimeException {

    public QuoteNotFoundException(UUID id) {
        super("quote " + id + " does not exist");
    }
}
