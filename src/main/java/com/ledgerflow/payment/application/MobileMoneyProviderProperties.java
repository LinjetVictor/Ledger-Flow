package com.ledgerflow.payment.application;


import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("provider.mobile-money")
public record MobileMoneyProviderProperties(
        boolean enabled,
        String baseUrl,
        String consumerKey,
        String consumerSecret,
        String oauthPath,
        String transactionStatusPath,
        Duration connectTimeout,
        Duration readTimeout) {

    public MobileMoneyProviderProperties {
        if (enabled && (baseUrl == null || baseUrl.isBlank() || consumerKey == null || consumerKey.isBlank()
                || consumerSecret == null || consumerSecret.isBlank())) {
            throw new IllegalArgumentException("Provider base URL and OAuth credentials are required when mobile-money provider is enabled");
        }
        if (connectTimeout == null || connectTimeout.isNegative() || connectTimeout.isZero()
                || readTimeout == null || readTimeout.isNegative() || readTimeout.isZero()) {
            throw new IllegalArgumentException("Provider HTTP timeouts must be positive");
        }
    }
}
