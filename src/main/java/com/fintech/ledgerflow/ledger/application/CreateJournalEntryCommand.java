package com.fintech.ledgerflow.ledger.application;

import java.util.List;

public record CreateJournalEntryCommand(
        String idempotencyKey,
        String description,
        List<PostingRequest> postings) {
}
