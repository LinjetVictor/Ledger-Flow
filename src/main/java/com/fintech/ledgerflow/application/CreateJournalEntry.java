package com.fintech.ledgerflow.application;

import java.util.List;

public record CreateJournalEntry(
        String idempotencyKey,
        String description,
        List<PostingRequest> postings) {
}
