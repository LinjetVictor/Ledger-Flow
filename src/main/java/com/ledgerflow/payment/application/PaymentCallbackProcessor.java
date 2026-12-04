package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.*;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PaymentCallbackProcessor {

    private final PaymentRepository payments;
    private final OutboxEventRepository outbox;
    private final PaymentSettlementService settlement;

    PaymentCallbackProcessor(PaymentRepository payments, OutboxEventRepository outbox, PaymentSettlementService settlement) {
        this.payments = payments;
        this.outbox = outbox;
        this.settlement = settlement;
    }

    @Transactional
    void apply(ProviderCallbackCommand command) {
        Payment payment = payments.findByIdForUpdate(command.paymentId())
                .orElseThrow(() -> new PaymentNotFoundException("Payment %s does not exist".formatted(command.paymentId())));
        if (command.status() == PaymentStatus.SUCCEEDED) {
            settlement.settleSucceededPayment(payment, command.providerTransactionId());
        }
        payment.transitionTo(command.status());
        outbox.save(new OutboxEvent(
                UUID.randomUUID(), "PAYMENT", payment.getId(),
                "payment." + command.status().name().toLowerCase(),
                "{\"paymentId\":\"%s\",\"status\":\"%s\"}".formatted(payment.getId(), command.status())));
    }
}
