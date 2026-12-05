package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRecoveryAttempt;
import com.ledgerflow.payment.domain.PaymentRecoveryAttemptRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
class PaymentRecoveryAuditService {
    private final PaymentRecoveryAttemptRepository attempts;

    PaymentRecoveryAuditService(PaymentRecoveryAttemptRepository attempts) {
        this.attempts = attempts;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void record(Payment payment, RecoveryOutcome outcome, String detail) {
        attempts.save(new PaymentRecoveryAttempt(UUID.randomUUID(), payment.getId(), outcome.name(), detail));
    }

    enum RecoveryOutcome {
        RESOLVED,
        STILL_PENDING,
        PROVIDER_UNAVAILABLE,
        ERROR
    }
}
