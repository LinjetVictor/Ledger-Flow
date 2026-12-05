package com.ledgerflow.reconciliation.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;

public record ProviderStatementTransactionRequest(@NotBlank String providerTransactionId, @Positive long amountMinor,
                                                  @NotBlank String phoneNumber, @NotNull Instant occurredAt) {
}
