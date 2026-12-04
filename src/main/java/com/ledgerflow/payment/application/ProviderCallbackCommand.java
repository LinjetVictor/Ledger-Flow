package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.PaymentStatus;
import java.util.UUID;

public record ProviderCallbackCommand(
        String providerTransactionId,
        UUID paymentId,
        PaymentStatus status,
        String rawPayload) {
}
