package com.E2P.Exchange.backend.exception;

public class UnsupportedTransactionTypeException extends RuntimeException {

    public UnsupportedTransactionTypeException(String message) {
        super(message);
    }

    public UnsupportedTransactionTypeException(String message, Throwable cause) {
        super(message, cause);
    }
}