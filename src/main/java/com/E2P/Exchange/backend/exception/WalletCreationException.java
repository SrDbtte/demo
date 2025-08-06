package com.E2P.Exchange.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class WalletCreationException extends RuntimeException {
    public WalletCreationException(String message) {
        super(message);
    }
}