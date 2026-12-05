package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEvent;

public interface EventPublisher {
    void publish(OutboxEvent event);
}
