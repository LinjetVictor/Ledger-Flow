package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;

class UnconfiguredProviderStatusClient implements ProviderStatusClient {
    @Override
    public ProviderStatusResponse lookup(Payment payment) {
        throw new ProviderStatusUnavailableException("No provider status client is configured");
    }
}
