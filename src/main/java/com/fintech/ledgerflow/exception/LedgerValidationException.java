package com.example.app.exception;

public class LedgerValidationException extends RuntimeException {
    public LedgerValidationException(String message) {
        super(message);
    }
}
