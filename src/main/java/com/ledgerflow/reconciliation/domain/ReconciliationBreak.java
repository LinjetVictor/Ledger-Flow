package com.ledgerflow.reconciliation.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_breaks")
public class ReconciliationBreak {
    @Id
    private UUID id;
    private String breakKey;
    @Enumerated(EnumType.STRING)
    private ReconciliationBreakCategory category;
    private String detail;
    private UUID paymentId;
    private UUID providerStatementTransactionId;
    private UUID resolvedJournalEntryId;
    private Instant resolvedAt;
    private String status;

    protected ReconciliationBreak() {
    }

    public ReconciliationBreak(UUID id, String breakKey, ReconciliationBreakCategory category,
                               String detail, UUID paymentId,
                               UUID resolvedJournalEntryId, String status) {
        this.id = id;
        this.breakKey = breakKey;
        this.category = category;
        this.detail = detail;
        this.paymentId = paymentId;
        this.resolvedJournalEntryId = resolvedJournalEntryId;
        this.status = status;
    }

    public void resolve(UUID journalEntryId, Instant at) {
        if (!"OPEN".equals(status)) {
            throw new IllegalStateException("Reconciliation break %s is already resolved".formatted(id));
        }
        this.status = "RESOLVED";
        this.resolvedJournalEntryId = journalEntryId;
        this.resolvedAt = at;
    }

    public UUID getId() { return id; }
    public String getBreakKey() { return breakKey; }
}
