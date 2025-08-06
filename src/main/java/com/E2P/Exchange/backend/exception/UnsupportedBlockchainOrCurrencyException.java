package com.E2P.Exchange.backend.exception;

public class UnsupportedBlockchainOrCurrencyException extends RuntimeException {
    public UnsupportedBlockchainOrCurrencyException(String message) {
        super(message);
    }

    public UnsupportedBlockchainOrCurrencyException(String message, Throwable cause) {
        super(message, cause);
    }
}