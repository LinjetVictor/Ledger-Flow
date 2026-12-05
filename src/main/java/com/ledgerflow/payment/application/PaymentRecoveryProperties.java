package com.ledgerflow.payment.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("payment.recovery")
public record PaymentRecoveryProperties(Duration pendingThreshold) {
    public PaymentRecoveryProperties {
        if (pendingThreshold == null || pendingThreshold.isNegative() || pendingThreshold.isZero()) {
package com.ledgerflow.payment.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("payment.recovery")
public record PaymentRecoveryProperties(Duration pendingThreshold) {
    public PaymentRecoveryProperties {
        if (pendingThreshold == null || pendingThreshold.isNegative() || pendingThreshold.isZero()) {
            throw new IllegalArgumentException("Pending threshold must be positive");
        }
    }
}
        }
    }
}
