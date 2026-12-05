package com.ledgerflow.reconciliation.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_breaks")
public class ReconciliationBreak {
    @Id private UUID id;
    private String breakKey;
    @Enumerated(EnumType.STRING) private ReconciliationBreakCategory category;
    private UUID statementTransactionId;
    private UUID paymentId;
    private String detail;
    private String status;
    private UUID resolvedJournalEntryId;
    private Instant resolvedAt;

    protected ReconciliationBreak() {
    }

    public ReconciliationBreak(UUID id, String breakKey, ReconciliationBreakCategory category,
                               UUID statementTransactionId, UUID paymentId, String detail) {
        this.id = id;
        this.breakKey = breakKey;
        this.category = category;
        this.statementTransactionId = statementTransactionId;
        this.paymentId = paymentId;
        this.detail = detail;
        this.status = "OPEN";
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
