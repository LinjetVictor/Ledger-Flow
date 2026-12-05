package com.ledgerflow.reconciliation.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "provider_statement_transactions")
public class ProviderStatementTransaction {
    @Id
    private UUID id;
    private String providerTransactionId;
    private long amountMinor;
    private String phoneNumber;
    private Instant occurredAt;
    private UUID matchedPaymentId;
    private String matchType;

    protected ProviderStatementTransaction() {
    }

    public ProviderStatementTransaction(UUID id, String providerTransactionId, long amountMinor, String phoneNumber, Instant occurredAt) {
        this.id = id;
        this.providerTransactionId = providerTransactionId;
        this.amountMinor = amountMinor;
        this.phoneNumber = phoneNumber;
        this.occurredAt = occurredAt;
    }

    public void match(UUID paymentId, String type) {
        this.matchedPaymentId = paymentId;
        this.matchType = type;
    }

    public UUID getId() { return id; }
    public String getProviderTransactionId() { return providerTransactionId; }
    public long getAmountMinor() { return amountMinor; }
    public String getPhoneNumber() { return phoneNumber; }
    public Instant getOccurredAt() { return occurredAt; }
}
