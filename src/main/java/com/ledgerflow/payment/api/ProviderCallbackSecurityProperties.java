package com.ledgerflow.payment.api;

import java.time.Duration;

public record ProviderCallbackSecurityProperties(boolean enabled, String hmacSecret, Duration replayWindow) {
    public ProviderCallbackSecurityProperties {
        if (replayWindow == null || replayWindow.isNegative() || replayWindow.isZero()) {
            throw new IllegalArgumentException("providerCallback.replayWidow must be positive");
        }
        if (enabled && ( hmacSecret == null || hmacSecret.isBlank())) {
            throw new IllegalArgumentException("providerCallback.hmacSecret must be set");
        }
    }
}
