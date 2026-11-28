package com.fintech.ledgerflow.entity;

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
    private long amount;

    protected Posting() {}

    public Posting(UUID id, UUID journalEntryId, UUID accountId, long amount) {
        this.id = id;
        this.journalEntryId = journalEntryId;
        this.accountId = accountId;
        this.amount = amount;
    }
    
}
