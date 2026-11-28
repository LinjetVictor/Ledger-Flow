package com.fintech.ledgerflow.payment.application;

import org.springframework.stereotype.Service;

@Service
public class ProviderCallbackService {

    private final CallbackInboxService inbox;
    private final PaymentCallbackProcessor processor;

    public ProviderCallbackService(CallbackInboxService inbox, PaymentCallbackProcessor processor) {
        this.inbox = inbox;
        this.processor = processor;
    }

    public CallbackOutcome receive(ProviderCallbackCommand command) {
        boolean newlyRecorded = inbox.record(command.providerTransactionId(), command.paymentId(), command.status().name(), command.rawPayload());
        if (!newlyRecorded && inbox.isProcessed(command.providerTransactionId())) {
            return CallbackOutcome.DUPLICATE;
        }
        try {
            processor.apply(command);
            inbox.markProcessed(command.providerTransactionId());
            return CallbackOutcome.APPLIED;
        } catch (IllegalPaymentTransitionException | PaymentNotFoundException exception) {
            inbox.flagForReview(command.providerTransactionId(), exception.getMessage());
            inbox.markProcessed(command.providerTransactionId());
            return CallbackOutcome.FLAGGED_FOR_REVIEW;
        }
    }

    public enum CallbackOutcome {
        APPLIED,
        DUPLICATE,
        FLAGGED_FOR_REVIEW
    }
}
