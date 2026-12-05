package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEventRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class OutboxPublicationService {
    private final OutboxEventRepository events;

    OutboxPublicationService(OutboxEventRepository events) {
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void markPublished(UUID eventId, String workerId, Instant publishedAt) {
        events.markPublished(eventId, workerId, publishedAt);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void releaseClaim(UUID eventId, String workerId) {
        events.releaseClaim(eventId, workerId);
    }
}
