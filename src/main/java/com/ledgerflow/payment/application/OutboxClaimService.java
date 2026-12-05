package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.OutboxEvent;
import com.ledgerflow.payment.domain.OutboxEventRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class OutboxClaimService {
    private final OutboxEventRepository events;

    OutboxClaimService(OutboxEventRepository events) {
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    List<OutboxEvent> claim(String workerId, Instant now, Instant lockedUntil, int batchSize) {
        return events.claimUnpublished(workerId, now, lockedUntil, batchSize);
    }
}

