package com.ledgerflow.reconciliation.application;

import java.time.Instant;

public record StatementImportCommand(String providerTransactionId, long amountMinor,
                                     String phoneNumber, Instant occurredAt) {
}
