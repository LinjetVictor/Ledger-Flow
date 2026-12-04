package com.ledgerflow.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.payment.domain.PaymentStatus;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProviderCallbackServiceTest {
    @Mock
    private CallbackInboxService inbox;
    @Mock
    private PaymentCallbackProcessor processor;
    @InjectMocks
    private ProviderCallbackService service;

    @Test
    void ignoresAnAlreadyProcessedProviderCallback() {
        ProviderCallbackCommand command = command();
        when(inbox.record(any(), any(), any(), any())).thenReturn(false);
        when(inbox.isProcessed(command.providerTransactionId())).thenReturn(true);

        ProviderCallbackService.CallbackOutcome outcome = service.receive(command);

        assertThat(outcome).isEqualTo(ProviderCallbackService.CallbackOutcome.DUPLICATE);
        verify(processor, never()).apply(any());
    }

    @Test
    void retriesAnInboxRecordThatWasNotProcessed() {
        ProviderCallbackCommand command = command();
        when(inbox.record(any(), any(), any(), any())).thenReturn(false);
        when(inbox.isProcessed(command.providerTransactionId())).thenReturn(false);

        ProviderCallbackService.CallbackOutcome outcome = service.receive(command);

        assertThat(outcome).isEqualTo(ProviderCallbackService.CallbackOutcome.APPLIED);
        verify(processor).apply(command);
        verify(inbox).markProcessed(command.providerTransactionId());
    }

    @Test
    void flagsAnIllegalTransitionForReview() {
        ProviderCallbackCommand command = command();
        when(inbox.record(any(), any(), any(), any())).thenReturn(true);
        doThrow(new IllegalPaymentTransitionException("Cannot transition payment"))
                .when(processor).apply(command);

        ProviderCallbackService.CallbackOutcome outcome = service.receive(command);

        assertThat(outcome).isEqualTo(ProviderCallbackService.CallbackOutcome.FLAGGED_FOR_REVIEW);
        verify(inbox).flagForReview(command.providerTransactionId(), "Cannot transition payment");
        verify(inbox).markProcessed(command.providerTransactionId());
    }

    private ProviderCallbackCommand command() {
        return new ProviderCallbackCommand("MPE-123", UUID.randomUUID(), PaymentStatus.SUCCEEDED, "{}");
    }
}
