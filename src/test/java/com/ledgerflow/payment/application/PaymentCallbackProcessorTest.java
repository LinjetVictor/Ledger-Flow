package com.ledgerflow.payment.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.payment.domain.OutboxEventRepository;
import com.ledgerflow.payment.domain.Payment;
import com.ledgerflow.payment.domain.PaymentRepository;
import com.ledgerflow.payment.domain.PaymentStatus;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentCallbackProcessorTest {
    @Mock
    private PaymentRepository payments;
    @Mock
    private OutboxEventRepository outbox;
    @Mock
    private PaymentSettlementService settlement;
    @InjectMocks
    private PaymentCallbackProcessor processor;

    @Test
    void settlesBeforeMarkingPaymentSuccessful() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = pendingPayment(paymentId);
        when(payments.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));

        processor.apply(new ProviderCallbackCommand("MPE-123", paymentId, PaymentStatus.SUCCEEDED, "{}"));

        verify(settlement).settleSucceededPayment(payment, "MPE-123");
        verify(outbox).save(any());
    }

    @Test
    void doesNotPostLedgerEntryForFailedPayment() {
        UUID paymentId = UUID.randomUUID();
        when(payments.findByIdForUpdate(paymentId)).thenReturn(Optional.of(pendingPayment(paymentId)));

        processor.apply(new ProviderCallbackCommand("MPE-124", paymentId, PaymentStatus.FAILED, "{}"));

        verify(settlement, never()).settleSucceededPayment(any(), any());
        verify(outbox).save(any());
    }

    private Payment pendingPayment(UUID id) {
        Payment payment = new Payment(id, "order-1", 1_500, "254700000000");
        payment.markPending();
        return payment;
    }
}
