package com.fintech.ledgerflow.payments.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreatePaymentRequest (
        @NotBlank String merchantReference,
        @Positive long amount,
        @NotBlank String phoneNumber
){}
