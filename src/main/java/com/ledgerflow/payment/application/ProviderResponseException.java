package com.ledgerflow.payment.application;

public class ProviderResponseException extends RuntimeException {
    public ProviderResponseException(String message) {
        super(message);
    }

    public ProviderResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
