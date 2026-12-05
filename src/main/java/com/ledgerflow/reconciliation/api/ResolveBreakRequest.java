package com.ledgerflow.reconciliation.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record ResolveBreakRequest(@NotNull UUID debitAccountId, @NotNull UUID creditAccountId,
                                  @Positive long amountMinor, @NotBlank String description) {
}
