package com.gkcontas.pricing.web;

import com.gkcontas.pricing.quote.QuoteService;
import com.gkcontas.pricing.web.QuoteRequests.CreateQuote;
import com.gkcontas.pricing.web.QuoteRequests.Item;
import com.gkcontas.pricing.web.Responses.QuoteResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/quotes")
@RequiredArgsConstructor
class QuoteController {

    private final QuoteService quotes;

    @PostMapping
    ResponseEntity<QuoteResponse> create(@Valid @RequestBody CreateQuote request) {
        var quote = quotes.create(request.customerTier(), request.couponCode(),
                request.items().stream().map(Item::toLineItem).toList());
        return ResponseEntity.created(URI.create("/quotes/" + quote.getId()))
                .body(QuoteResponse.of(quote));
    }

    @GetMapping("/{id}")
    QuoteResponse get(@PathVariable UUID id) {
        return QuoteResponse.of(quotes.get(id));
    }
}
