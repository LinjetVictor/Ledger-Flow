package com.ledgerflow.payment.api;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("provider.callback-auth")
public record ProviderCallbackSecurityProperties(boolean enabled, String hmacSecret, Duration replayWindow) {
    public ProviderCallbackSecurityProperties {
        if (replayWindow == null || replayWindow.isNegative() || replayWindow.isZero()) {
package com.ledgerflow.payment.api;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("provider.callback-auth")
public record ProviderCallbackSecurityProperties(boolean enabled, String hmacSecret, Duration replayWindow) {
    public ProviderCallbackSecurityProperties {
        if (replayWindow == null || replayWindow.isNegative() || replayWindow.isZero()) {
            throw new IllegalArgumentException("provider.callback-auth.replay-window must be positive");
        }
        if (enabled && (hmacSecret == null || hmacSecret.isBlank())) {
            throw new IllegalArgumentException("provider.callback-auth.hmac-secret is required when callback authentication is enabled");
        }
    }
}
        }
        if (enabled && (hmacSecret == null || hmacSecret.isBlank())) {
            throw new IllegalArgumentException("provider.callback-auth.hmac-secret is required when callback authentication is enabled");
        }
        }
    }
}
