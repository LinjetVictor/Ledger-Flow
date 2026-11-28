package com.fintech.ledgerflow.ledger.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "postings")
public class Posting {

    @Id
    private UUID id;
    private UUID journalEntryId;
    private UUID accountId;
    private long amountMinor;

    protected Posting() {
    }

    public Posting(UUID id, UUID journalEntryId, UUID accountId, long amountMinor) {
        this.id = id;
        this.journalEntryId = journalEntryId;
        this.accountId = accountId;
        this.amountMinor = amountMinor;
    }
}
