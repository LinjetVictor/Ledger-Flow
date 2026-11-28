package com.fintech.ledgerflow.payments.application;

public class IllegalPaymentTransitionException extends RuntimeException {
    public IllegalPaymentTransitionException(String message) {
        super(message);
    }
}
