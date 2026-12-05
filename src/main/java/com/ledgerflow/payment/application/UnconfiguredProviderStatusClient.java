package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(ProviderStatusClient.class)
class UnconfiguredProviderStatusClient implements ProviderStatusClient {
    @Override
    public ProviderStatusResponse lookup(Payment payment) {
        throw new ProviderStatusUnavailableException("No provider status client is configured");
    }
}
