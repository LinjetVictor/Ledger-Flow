package com.ledgerflow.payment.application;

import java.time.Duration;

public record PaymentRecoveryProperties(Duration pendingThreshold) {
    public PaymentRecoveryProperties {
        if (pendingThreshold == null || pendingThreshold.isNegative() || pendingThreshold.isZero()) {
            throw new IllegalArgumentException("Pending threshold must be positive");
        }
    }
}
