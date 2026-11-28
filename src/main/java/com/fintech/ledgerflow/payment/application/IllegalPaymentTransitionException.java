package com.fintech.ledgerflow.payment.application;

public class IllegalPaymentTransitionException extends RuntimeException {
    public IllegalPaymentTransitionException(String message) {
        super(message);
    }
}
