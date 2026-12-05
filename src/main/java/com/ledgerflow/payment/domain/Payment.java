package com.ledgerflow.payment.domain;

import com.ledgerflow.payment.application.IllegalPaymentTransitionException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private UUID id;
    private String merchantReference;
    private long amountMinor;
    private String phoneNumber;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    @Version
    private long version;
    private Instant createdAt;
    private Instant updatedAt;

    protected Payment() {
    }

    public Payment(UUID id, String merchantReference, long amountMinor, String phoneNumber) {
        this.id = id;
        this.merchantReference = merchantReference;
        this.amountMinor = amountMinor;
        this.phoneNumber = phoneNumber;
        this.status = PaymentStatus.INITIATED;
    }

    @PrePersist
    void initializeTimestamps() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void updateTimestamp() {
        updatedAt = Instant.now();
    }

    public void markPending() {
        transitionTo(PaymentStatus.PENDING);
    }

    public void transitionTo(PaymentStatus target) {
        boolean allowed = (status == PaymentStatus.INITIATED && target == PaymentStatus.PENDING)
                || (status == PaymentStatus.PENDING && (target == PaymentStatus.SUCCEEDED
                || target == PaymentStatus.FAILED || target == PaymentStatus.TIMED_OUT));
        if (!allowed) {
            throw new IllegalPaymentTransitionException("Cannot transition payment %s from %s to %s"
                    .formatted(id, status, target));
        }
        status = target;
    }

    public UUID getId() {
        return id;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public String getMerchantReference() {
        return merchantReference;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
