package com.ledgerflow.payment.application;

public class ProviderStatusUnavailableException extends RuntimeException {
    public ProviderStatusUnavailableException(String message) {
        super(message);
    }
}
