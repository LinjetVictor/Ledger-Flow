package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRepository;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "payment.recovery.enabled", havingValue = "true", matchIfMissing = true)
public class PendingPaymentRecoveryJob {
    private static final Logger log = LoggerFactory.getLogger(PendingPaymentRecoveryJob.class);

    private final PaymentRepository payments;
    private final ProviderStatusClient provider;
    private final ProviderCallbackService callbacks;
    private final PaymentRecoveryAuditService audit;
    private final PaymentRecoveryProperties properties;
    private final Clock clock;

    @Autowired
    public PendingPaymentRecoveryJob(PaymentRepository payments, ProviderStatusClient provider,
                                     ProviderCallbackService callbacks, PaymentRecoveryAuditService audit,
                                     PaymentRecoveryProperties properties) {
        this(payments, provider, callbacks, audit, properties, Clock.systemUTC());
    }

    PendingPaymentRecoveryJob(PaymentRepository payments, ProviderStatusClient provider,
                              ProviderCallbackService callbacks, PaymentRecoveryAuditService audit,
                              PaymentRecoveryProperties properties, Clock clock) {
        this.payments = payments;
        this.provider = provider;
        this.callbacks = callbacks;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${payment.recovery.fixed-delay:PT5M}")
    public void recoverPendingPayments() {
        Instant cutoff = clock.instant().minus(properties.pendingThreshold());
        List<Payment> overdue = payments.findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, cutoff);
        overdue.forEach(this::recover);
    }

    private void recover(Payment payment) {
        try {
            ProviderStatusResponse response = provider.lookup(payment);
            if (!response.isTerminal()) {
                audit.record(payment, PaymentRecoveryAuditService.RecoveryOutcome.STILL_PENDING, "Provider still reports PENDING");
                return;
            }
            callbacks.receive(new ProviderCallbackCommand(
                    response.providerTransactionId(), payment.getId(), response.status(), response.rawPayload()));
            audit.record(payment, PaymentRecoveryAuditService.RecoveryOutcome.RESOLVED,
                    "Provider reports " + response.status());
        } catch (ProviderStatusUnavailableException exception) {
            audit.record(payment, PaymentRecoveryAuditService.RecoveryOutcome.PROVIDER_UNAVAILABLE, exception.getMessage());
            log.warn("Provider status lookup unavailable for payment {}", payment.getId());
        } catch (RuntimeException exception) {
            audit.record(payment, PaymentRecoveryAuditService.RecoveryOutcome.ERROR, exception.getMessage());
            log.error("Payment recovery failed for payment {}", payment.getId(), exception);
        }
    }
}
