package com.fintech.ledgerflow.ledger.application;

import java.util.UUID;

public record PostingRequest(UUID accountId, long amountMinor) {
}
