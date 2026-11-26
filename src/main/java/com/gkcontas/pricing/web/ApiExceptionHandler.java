package com.gkcontas.pricing.web;

import com.gkcontas.pricing.coupon.CouponAlreadyExistsException;
import com.gkcontas.pricing.coupon.CouponNotFoundException;
import com.gkcontas.pricing.engine.CouponRejectedException;
import com.gkcontas.pricing.quote.QuoteNotFoundException;
import com.gkcontas.pricing.quote.UnknownCouponException;
import com.gkcontas.pricing.web.Responses.ErrorResponse;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(CouponRejectedException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    ErrorResponse rejected(CouponRejectedException e) {
        return new ErrorResponse("COUPON_" + e.getReason().name(), e.getMessage());
    }

    @ExceptionHandler(UnknownCouponException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    ErrorResponse unknownCoupon(UnknownCouponException e) {
        return new ErrorResponse("COUPON_UNKNOWN", e.getMessage());
    }

    @ExceptionHandler({QuoteNotFoundException.class, CouponNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorResponse notFound(RuntimeException e) {
        return new ErrorResponse("NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(CouponAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorResponse conflict(CouponAlreadyExistsException e) {
        return new ErrorResponse("COUPON_ALREADY_EXISTS", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return new ErrorResponse("VALIDATION_FAILED", message);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class, IllegalArgumentException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse badRequest(Exception e) {
        return new ErrorResponse("BAD_REQUEST", "request is malformed");
    }
}
