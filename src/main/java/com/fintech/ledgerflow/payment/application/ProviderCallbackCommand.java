package com.fintech.ledgerflow.payment.application;

import java.util.UUID;

public record ProviderCallbackCommand(
        String providerTransactionId,
        UUID paymentId,
        com.fintech.ledgerflow.payment.domain.@jakarta.validation.constraints.NotNull PaymentStatus status,
        String rawPayload) {
}
