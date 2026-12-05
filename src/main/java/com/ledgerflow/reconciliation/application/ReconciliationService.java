package com.ledgerflow.reconciliation.application;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRepository;
import com.ledgerflow.payment.domain.PaymentStatus;
import com.ledgerflow.payment.domain.ProviderCallbackInboxRepository;
import com.ledgerflow.reconciliation.domain.ProviderStatementTransaction;
import com.ledgerflow.reconciliation.domain.ProviderStatementTransactionRepository;
import com.ledgerflow.reconciliation.domain.ReconciliationBreakCategory;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class ReconciliationService {
    private final ProviderStatementTransactionRepository statements;
    private final ProviderCallbackInboxRepository inbox;
    private final PaymentRepository payments;
    private final ReconciliationBreakService breaks;
    private final ReconciliationProperties properties;
    private final Clock clock;

    @Autowired
    public ReconciliationService(ProviderStatementTransactionRepository statements, ProviderCallbackInboxRepository inbox,
                                 PaymentRepository payments, ReconciliationBreakService breaks,
                                 ReconciliationProperties properties) {
        this(statements, inbox, payments, breaks, properties, Clock.systemUTC());
    }

    ReconciliationService(ProviderStatementTransactionRepository statements, ProviderCallbackInboxRepository inbox,
                          PaymentRepository payments, ReconciliationBreakService breaks,
                          ReconciliationProperties properties, Clock clock) {
        this.statements = statements;
        this.inbox = inbox;
        this.payments = payments;
        this.breaks = breaks;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public StatementImportResult importTransaction(StatementImportCommand command) {
        Optional<ProviderStatementTransaction> existing = statements.findByProviderTransactionId(command.providerTransactionId());
        if (existing.isPresent()) {
            record(existing.get(), ReconciliationBreakCategory.DUPLICATE, null,
                    "Provider statement transaction was imported more than once");
            return StatementImportResult.DUPLICATE;
        }

        ProviderStatementTransaction statement = statements.save(new ProviderStatementTransaction(
                UUID.randomUUID(), command.providerTransactionId(), command.amountMinor(), command.phoneNumber(), command.occurredAt()));
        Optional<Payment> exact = inbox.findByProviderTransactionId(command.providerTransactionId())
                .flatMap(callback -> payments.findById(callback.getPaymentId()))
                .filter(payment -> payment.getStatus() == PaymentStatus.SUCCEEDED);
        if (exact.isPresent()) {
            statement.match(exact.get().getId(), "EXACT");
            recordTimingDifference(statement, exact.get());
            return StatementImportResult.EXACT_MATCH;
        }

        Instant from = command.occurredAt().minus(properties.matchWindow());
        Instant to = command.occurredAt().plus(properties.matchWindow());
        List<Payment> fuzzy = payments.findSucceededByAmountPhoneAndCreatedAtBetween(
                command.amountMinor(), command.phoneNumber(), from, to);
        if (fuzzy.size() == 1) {
            statement.match(fuzzy.getFirst().getId(), "FUZZY");
            recordTimingDifference(statement, fuzzy.getFirst());
            return StatementImportResult.FUZZY_MATCH;
        }
        if (fuzzy.size() > 1) {
            record(statement, ReconciliationBreakCategory.DUPLICATE, null,
                    "More than one internal payment matches amount, phone number, and time window");
            return StatementImportResult.BREAK_RECORDED;
        }

        List<Payment> amountMismatch = payments.findSucceededByPhoneAndCreatedAtBetween(command.phoneNumber(), from, to);
        if (!amountMismatch.isEmpty()) {
            record(statement, ReconciliationBreakCategory.AMOUNT_MISMATCH, amountMismatch.getFirst().getId(),
                    "Provider amount %d differs from internal amount %d".formatted(command.amountMinor(), amountMismatch.getFirst().getAmountMinor()));
        } else {
            record(statement, ReconciliationBreakCategory.MISSING_IN_LEDGER, null,
                    "No successful internal payment matches this provider transaction");
        }
        return StatementImportResult.BREAK_RECORDED;
    }

    @Transactional
    public void recordMissingAtProvider() {
        Instant cutoff = clock.instant().minus(properties.providerStatementGracePeriod());
        payments.findByStatusAndCreatedAtBefore(PaymentStatus.SUCCEEDED, cutoff).stream()
                .filter(payment -> !statements.existsByMatchedPaymentId(payment.getId()))
                .forEach(payment -> breaks.record("payment:%s:%s".formatted(payment.getId(), ReconciliationBreakCategory.MISSING_AT_PROVIDER),
                        ReconciliationBreakCategory.MISSING_AT_PROVIDER, null, payment.getId(),
                        "No provider statement transaction has been matched after the grace period"));
    }

    private void recordTimingDifference(ProviderStatementTransaction statement, Payment payment) {
        if (payment.getCreatedAt() == null) {
            return;
        }
        LocalDate statementDay = statement.getOccurredAt().atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate paymentDay = payment.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
        if (!statementDay.equals(paymentDay)) {
            record(statement, ReconciliationBreakCategory.TIMING_DIFFERENCE, payment.getId(),
                    "Provider statement date %s differs from internal payment date %s".formatted(statementDay, paymentDay));
        }
    }

    private void record(ProviderStatementTransaction statement, ReconciliationBreakCategory category, UUID paymentId, String detail) {
        breaks.record("statement:%s:%s".formatted(statement.getId(), category), category, statement.getId(), paymentId, detail);
    }
}
