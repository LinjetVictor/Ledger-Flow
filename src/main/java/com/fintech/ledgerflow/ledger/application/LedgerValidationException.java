package com.fintech.ledgerflow.ledger.application;

public class LedgerValidationException extends RuntimeException {
    public LedgerValidationException(String message) {
        super(message);
    }
}
