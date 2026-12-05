package com.ledgerflow.reconciliation.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("reconciliation")
public record ReconciliationProperties(Duration matchWindow, Duration providerStatementGracePeriod) {
    public ReconciliationProperties {
        if (matchWindow == null || matchWindow.isNegative() || matchWindow.isZero()) {
            throw new IllegalArgumentException("reconciliation.match-window must be positive");
        }
        if (providerStatementGracePeriod == null || providerStatementGracePeriod.isNegative() || providerStatementGracePeriod.isZero()) {
            throw new IllegalArgumentException("reconciliation.provider-statement-grace-period must be positive");
        }
    }
}
