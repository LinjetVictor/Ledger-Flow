package com.ledgerflow.payment.domain;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "payment_recovery_attempts")
public class PaymentRecoveryAttempt {
    @Id
    private UUID id;
    private UUID paymentId;
    private String outcome;
    private String detail;
    private String outcome;

    protected PaymentRecoveryAttempt() {
    }

package com.ledgerflow.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "payment_recovery_attempts")
public class PaymentRecoveryAttempt {
    @Id
    private UUID id;
    private UUID paymentId;
    private String detail;
    private String outcome;

    protected PaymentRecoveryAttempt() {
    }

    public PaymentRecoveryAttempt(UUID id, UUID paymentId, String detail, String outcome) {
        this.id = id;
        this.paymentId = paymentId;
        this.detail = detail;
        this.outcome = outcome;
    }
}
        this.id = id;
        this.paymentId = paymentId;
        this.outcome = outcome;
        this.detail = detail;
        this.outcome = outcome;
    }
}
