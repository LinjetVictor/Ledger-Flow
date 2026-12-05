package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;

public interface ProviderStatusClient {
    ProviderStatusResponse lookup(Payment payment);
}
