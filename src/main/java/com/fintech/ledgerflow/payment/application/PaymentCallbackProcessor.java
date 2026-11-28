package com.fintech.ledgerflow.payment.application;


import java.util.UUID;

import com.fintech.ledgerflow.payment.domain.OutboxEvent;
import com.fintech.ledgerflow.payment.domain.OutboxEventRepository;
import com.fintech.ledgerflow.payment.domain.Payment;
import com.fintech.ledgerflow.payment.domain.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PaymentCallbackProcessor {

    private final PaymentRepository payments;
    private final OutboxEventRepository outbox;

    PaymentCallbackProcessor(PaymentRepository payments, OutboxEventRepository outbox) {
        this.payments = payments;
        this.outbox = outbox;
    }

    @Transactional
    void apply(ProviderCallbackCommand command) {
        Payment payment = payments.findByIdForUpdate(command.paymentId())
                .orElseThrow(() -> new PaymentNotFoundException("Payment %s does not exist".formatted(command.paymentId())));
        payment.transitionTo(command.status());
        outbox.save(new OutboxEvent(
                UUID.randomUUID(), "PAYMENT", payment.getId(),
                "payment." + command.status().name().toLowerCase(),
                "{\"paymentId\":\"%s\",\"status\":\"%s\"}".formatted(payment.getId(), command.status())));
    }
}
