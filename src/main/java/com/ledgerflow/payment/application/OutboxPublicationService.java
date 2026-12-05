package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEventRepository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxPublicationService {
    private final OutboxEventRepository events;

package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEventRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxPublicationService {
    private final OutboxEventRepository events;

    public OutboxPublicationService(OutboxEventRepository events) {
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
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void markPublished(UUID eventId, String workerId, Instant publishedAt) {
        events.markPublished(eventId, workerId, publishedAt);
    }

package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEventRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxPublicationService {
    private final OutboxEventRepository events;

    public OutboxPublicationService(OutboxEventRepository events) {
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void markPublished(UUID eventId, String workerId, Instant publishedAt) {
        events.markPublished(eventId, workerId, publishedAt);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    void releaseClaim(UUID eventId, String workerId) {
        events.releaseClaim(eventId, workerId);
    }
}
    void releaseClaim(UUID eventId, String workerId) {
        events.releaseClaim(eventId, workerId);
    }

}
