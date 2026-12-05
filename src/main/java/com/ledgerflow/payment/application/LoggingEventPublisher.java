package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Safe development default; replace with Kafka, RabbitMQ, or webhook delivery in production. */
class LoggingEventPublisher implements EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public void publish(OutboxEvent event) {
        log.info("Publishing outbox event {} ({}) for {} {}", event.getId(), event.getEventType(),
                event.getAggregateType(), event.getAggregateId());
    }
}
