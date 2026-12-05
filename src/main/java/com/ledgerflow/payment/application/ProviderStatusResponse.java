package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.PaymentStatus;

public record ProviderStatusResponse(String providerTransactionId, PaymentStatus status, String rawPayload) {
    public boolean isTerminal() {
        return status == PaymentStatus.SUCCEEDED || status == PaymentStatus.FAILED || status == PaymentStatus.TIMED_OUT;
    }
}
