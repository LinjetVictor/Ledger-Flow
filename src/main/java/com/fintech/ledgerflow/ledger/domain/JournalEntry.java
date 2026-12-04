package com.fintech.ledgerflow.ledger.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "journal_entries")
public class JournalEntry {

    @Id
    private UUID id;
    private String idempotencyKey;
    private String description;

    protected JournalEntry() {
    }

    public JournalEntry(UUID id, String idempotencyKey, String description) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.description = description;
    }

    public UUID getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}
