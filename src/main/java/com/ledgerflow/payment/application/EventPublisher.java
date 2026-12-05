package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEvent;

/** Transport boundary for delivering reliable outbox events to other systems. */
public interface EventPublisher {
    void publish(OutboxEvent event);
}
