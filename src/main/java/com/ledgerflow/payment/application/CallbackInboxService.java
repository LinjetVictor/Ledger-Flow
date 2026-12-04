package com.ledgerflow.payment.application;

import com.ledgerflow.payment.domain.ProviderCallbackInboxRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallbackInboxService {

    private final ProviderCallbackInboxRepository inbox;

    public CallbackInboxService(ProviderCallbackInboxRepository inbox) {
        this.inbox = inbox;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean record(String providerTransactionId, UUID paymentId, String eventStatus, String rawPayload) {
        return inbox.insertIfAbsent(UUID.randomUUID(), providerTransactionId, paymentId, eventStatus, rawPayload) == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void flagForReview(String providerTransactionId, String reason) {
        inbox.markForReview(providerTransactionId, reason);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessed(String providerTransactionId) {
        inbox.markProcessed(providerTransactionId);
    }

    @Transactional(readOnly = true)
    public boolean isProcessed(String providerTransactionId) {
        return inbox.isProcessed(providerTransactionId);
    }
}
