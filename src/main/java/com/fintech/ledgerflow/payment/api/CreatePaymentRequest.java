package com.fintech.ledgerflow.payment.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreatePaymentRequest(
        @NotBlank String merchantReference,
        @Positive long amountMinor,
        @NotBlank String phoneNumber) {
}
