package com.E2P.Exchange.backend.exception;

public class InvalidBlockchainResponseException extends RuntimeException {
    public InvalidBlockchainResponseException(String message) {
        super(message);
    }

    public InvalidBlockchainResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
