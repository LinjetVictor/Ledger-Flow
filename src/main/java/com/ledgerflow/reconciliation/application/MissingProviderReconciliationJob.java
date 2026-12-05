package com.ledgerflow.reconciliation.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "reconciliation.missing-provider-enabled", havingValue = "true", matchIfMissing = true)
class MissingProviderReconciliationJob {
    private final ReconciliationService reconciliation;

    MissingProviderReconciliationJob(ReconciliationService reconciliation) {
        this.reconciliation = reconciliation;
    }

    @Scheduled(fixedDelayString = "${reconciliation.missing-provider-fixed-delay:PT1H}")
    void recordMissingProviderTransactions() {
        reconciliation.recordMissingAtProvider();
    }
}
