package com.ledgerflow.payment.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRepository;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PendingPaymentRecoveryJobTest {
    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock private PaymentRepository payments;
    @Mock private ProviderStatusClient provider;
    @Mock private ProviderCallbackService callbacks;
    @Mock private PaymentRecoveryAuditService audit;

    @Test
    void resolvesMissingCallbackThroughTheNormalCallbackPipeline() {
        Payment payment = payment();
        when(payments.findByStatusAndCreatedAtBefore(eq(PaymentStatus.PENDING), any()))
                .thenReturn(List.of(payment));
        when(provider.lookup(payment)).thenReturn(new ProviderStatusResponse("MPE-100", PaymentStatus.SUCCEEDED, "{\"result\":\"success\"}"));
        PendingPaymentRecoveryJob job = job();

        job.recoverPendingPayments();

        ArgumentCaptor<ProviderCallbackCommand> command = ArgumentCaptor.forClass(ProviderCallbackCommand.class);
        verify(callbacks).receive(command.capture());
        org.assertj.core.api.Assertions.assertThat(command.getValue())
                .isEqualTo(new ProviderCallbackCommand("MPE-100", payment.getId(), PaymentStatus.SUCCEEDED, "{\"result\":\"success\"}"));
        verify(audit).record(payment, PaymentRecoveryAuditService.RecoveryOutcome.RESOLVED, "Provider reports SUCCEEDED");
    }

    @Test
    void recordsProviderUnavailableAndLeavesPaymentUntouched() {
        Payment payment = payment();
        when(payments.findByStatusAndCreatedAtBefore(eq(PaymentStatus.PENDING), any()))
                .thenReturn(List.of(payment));
        when(provider.lookup(payment)).thenThrow(new ProviderStatusUnavailableException("timeout"));

        job().recoverPendingPayments();

        verify(callbacks, never()).receive(any());
        verify(audit).record(payment, PaymentRecoveryAuditService.RecoveryOutcome.PROVIDER_UNAVAILABLE, "timeout");
    }

    @Test
    void recordsStillPendingWithoutApplyingAStateChange() {
        Payment payment = payment();
        when(payments.findByStatusAndCreatedAtBefore(eq(PaymentStatus.PENDING), any()))
                .thenReturn(List.of(payment));
        when(provider.lookup(payment)).thenReturn(new ProviderStatusResponse("MPE-101", PaymentStatus.PENDING, "{}"));

        job().recoverPendingPayments();

        verify(callbacks, never()).receive(any());
        verify(audit).record(payment, PaymentRecoveryAuditService.RecoveryOutcome.STILL_PENDING, "Provider still reports PENDING");
    }

    private PendingPaymentRecoveryJob job() {
        return new PendingPaymentRecoveryJob(payments, provider, callbacks, audit,
                new PaymentRecoveryProperties(Duration.ofMinutes(15)), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Payment payment() {
        return new Payment(UUID.randomUUID(), "order-" + UUID.randomUUID(), 1_500, "254700000000");
    }
}
