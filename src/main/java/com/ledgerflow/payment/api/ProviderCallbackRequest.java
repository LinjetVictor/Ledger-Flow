package com.ledgerflow.payment.api;

import com.ledgerflow.payment.domain.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ProviderCallbackRequest(
        @NotBlank String providerTransactionId,
        @NotNull UUID paymentId,
        @NotNull PaymentStatus status) {
}
