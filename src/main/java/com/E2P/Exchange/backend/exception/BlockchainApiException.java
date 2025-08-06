package com.E2P.Exchange.backend.exception;

public class BlockchainApiException extends RuntimeException {
    public BlockchainApiException(String message) {
        super(message);
    }

    public BlockchainApiException(String message, Throwable cause) {
        super(message, cause);
    }
}