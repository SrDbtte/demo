package com.E2P.Exchange.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST) // O HttpStatus.CONFLICT si es por un estado que impide la acción
public class InvalidOtcDealStateException extends RuntimeException {
    public InvalidOtcDealStateException(String message) {
        super(message);
    }
}