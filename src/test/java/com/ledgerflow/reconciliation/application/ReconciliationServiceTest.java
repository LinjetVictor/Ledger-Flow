package com.ledgerflow.reconciliation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRepository;
import com.ledgerflow.payment.domain.PaymentStatus;
import com.ledgerflow.payment.domain.ProviderCallbackInbox;
import com.ledgerflow.payment.domain.ProviderCallbackInboxRepository;
import com.ledgerflow.reconciliation.domain.ProviderStatementTransaction;
import com.ledgerflow.reconciliation.domain.ProviderStatementTransactionRepository;
import com.ledgerflow.reconciliation.domain.ReconciliationBreakCategory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {
    @Mock private ProviderStatementTransactionRepository statements;
    @Mock private ProviderCallbackInboxRepository inbox;
    @Mock private PaymentRepository payments;
    @Mock private ReconciliationBreakService breaks;

    @Test
    void exactMatchesProviderReceiptToSuccessfulPayment() {
        UUID paymentId = UUID.randomUUID();
        ProviderCallbackInbox callback = org.mockito.Mockito.mock(ProviderCallbackInbox.class);
        Payment payment = org.mockito.Mockito.mock(Payment.class);
        when(statements.findByProviderTransactionId("MPE-1")).thenReturn(Optional.empty());
        when(statements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(inbox.findByProviderTransactionId("MPE-1")).thenReturn(Optional.of(callback));
        when(callback.getPaymentId()).thenReturn(paymentId);
        when(payments.findById(paymentId)).thenReturn(Optional.of(payment));
        when(payment.getStatus()).thenReturn(PaymentStatus.SUCCEEDED);
        when(payment.getId()).thenReturn(paymentId);

        StatementImportResult result = service().importTransaction(command("MPE-1"));

        assertThat(result).isEqualTo(StatementImportResult.EXACT_MATCH);
        verify(breaks, never()).record(anyString(), any(), any(), any(), anyString());
    }

    @Test
    void classifiesUnmatchedProviderTransactionAsMissingInLedger() {
        when(statements.findByProviderTransactionId("MPE-2")).thenReturn(Optional.empty());
        when(statements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(inbox.findByProviderTransactionId("MPE-2")).thenReturn(Optional.empty());
        when(payments.findSucceededByAmountPhoneAndCreatedAtBetween(anyLong(), anyString(), any(), any())).thenReturn(List.of());
        when(payments.findSucceededByPhoneAndCreatedAtBetween(anyString(), any(), any())).thenReturn(List.of());

        StatementImportResult result = service().importTransaction(command("MPE-2"));

        assertThat(result).isEqualTo(StatementImportResult.BREAK_RECORDED);
        verify(breaks).record(anyString(), org.mockito.ArgumentMatchers.eq(ReconciliationBreakCategory.MISSING_IN_LEDGER),
                any(), org.mockito.ArgumentMatchers.isNull(), anyString());
    }

    @Test
    void classifiesInternalSuccessfulPaymentWithoutStatementAsMissingAtProvider() {
        Payment payment = org.mockito.Mockito.mock(Payment.class, Answers.RETURNS_DEEP_STUBS);
        UUID paymentId = UUID.randomUUID();
        when(payment.getId()).thenReturn(paymentId);
        when(payments.findByStatusAndCreatedAtBefore(org.mockito.ArgumentMatchers.eq(PaymentStatus.SUCCEEDED), any()))
                .thenReturn(List.of(payment));
        when(statements.existsByMatchedPaymentId(paymentId)).thenReturn(false);

        service().recordMissingAtProvider();

        verify(breaks).record(anyString(), org.mockito.ArgumentMatchers.eq(ReconciliationBreakCategory.MISSING_AT_PROVIDER),
                org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.eq(paymentId), anyString());
    }

    private ReconciliationService service() {
        return new ReconciliationService(statements, inbox, payments, breaks,
                new ReconciliationProperties(Duration.ofHours(2), Duration.ofHours(24)),
                Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC));
    }

    private StatementImportCommand command(String providerTransactionId) {
        return new StatementImportCommand(providerTransactionId, 1_500, "254700000000", Instant.parse("2026-12-05T11:00:00Z"));
    }
}
