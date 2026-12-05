package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "outbox.publisher.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisherJob {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherJob.class);
    private final String workerId = UUID.randomUUID().toString();
    private final OutboxClaimService claims;
    private final OutboxPublicationService publication;
    private final EventPublisher publisher;
    private final OutboxPublisherProperties properties;
    private final Clock clock;

    @Autowired
    public OutboxPublisherJob(OutboxClaimService claims, OutboxPublicationService publication,
                              EventPublisher publisher, OutboxPublisherProperties properties) {
        this(claims, publication, publisher, properties, Clock.systemUTC());
    }

    OutboxPublisherJob(OutboxClaimService claims, OutboxPublicationService publication,
                       EventPublisher publisher, OutboxPublisherProperties properties, Clock clock) {
        this.claims = claims;
        this.publication = publication;
        this.publisher = publisher;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${outbox.publisher.fixed-delay:PT10S}")
    public void publishPendingEvents() {
        Instant now = clock.instant();
        List<OutboxEvent> claimed = claims.claim(workerId, now, now.plus(properties.leaseDuration()), properties.batchSize());
        claimed.forEach(this::publish);
    }

    private void publish(OutboxEvent event) {
        try {
            publisher.publish(event);
            publication.markPublished(event.getId(), workerId, clock.instant());
        } catch (RuntimeException exception) {
            publication.releaseClaim(event.getId(), workerId);
            log.warn("Outbox event {} failed delivery and will be retried", event.getId(), exception);
        }
    }
}

