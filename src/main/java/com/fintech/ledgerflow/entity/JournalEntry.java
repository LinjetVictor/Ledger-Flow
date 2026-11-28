package com.fintech.ledgerflow.entity;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "journal_entries")
public class JournalEntry {

    @Id
    private UUID id;
    private String description;
    private String IdempotencyKey;

    protected JournalEntry() {}

    public JournalEntry(UUID id,String description, String IdempotencyKey) {
        this.description = description;
        this.id = id;
        this.IdempotencyKey = IdempotencyKey;
    }
    public UUID getId() {
        return id;
    }
    public String getIdempotencyKey() {
        return IdempotencyKey;
    }
}
