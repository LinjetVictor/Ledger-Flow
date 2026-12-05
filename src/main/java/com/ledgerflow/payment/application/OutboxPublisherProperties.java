package com.ledgerflow.payment.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("outbox.publisher")
public record OutboxPublisherProperties(int batchSize, Duration leaseDuration) {
    public OutboxPublisherProperties {
        if (batchSize < 1) {
            throw new IllegalArgumentException("outbox.publisher.batch-size must be at least one");
        }
        if (leaseDuration == null || leaseDuration.isZero() || leaseDuration.isNegative()) {
            throw new IllegalArgumentException("outbox.publisher.lease-duration must be positive");
        }
    }
}

