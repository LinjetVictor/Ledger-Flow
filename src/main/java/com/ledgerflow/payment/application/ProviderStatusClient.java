package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;

/**
 * Boundary for the payment provider's transaction-status API. Production
 * integrations should authenticate and map provider-specific responses here.
 */
public interface ProviderStatusClient {
    ProviderStatusResponse lookup(Payment payment);
}
