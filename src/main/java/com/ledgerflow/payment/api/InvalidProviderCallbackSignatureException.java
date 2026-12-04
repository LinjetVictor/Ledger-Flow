package com.ledgerflow.payment.api;

public class InvalidProviderCallbackSignatureException extends RuntimeException {
    public InvalidProviderCallbackSignatureException(String message) {
        super(message);
    }
}
