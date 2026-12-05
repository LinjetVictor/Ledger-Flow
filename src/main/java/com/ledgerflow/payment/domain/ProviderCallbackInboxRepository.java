package com.ledgerflow.payment.domain;

import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ProviderCallbackInboxRepository extends Repository<ProviderCallbackInbox, UUID> {

    Optional<ProviderCallbackInbox> findByProviderTransactionId(String providerTransactionId);

    @Modifying
    @Query(value = """
            INSERT INTO provider_callback_inbox (id, provider_transaction_id, payment_id, event_status, raw_payload)
            VALUES (:id, :providerTransactionId, :paymentId, :eventStatus, :rawPayload)
            ON CONFLICT (provider_transaction_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id,
                       @Param("providerTransactionId") String providerTransactionId,
                       @Param("paymentId") UUID paymentId,
                       @Param("eventStatus") String eventStatus,
                       @Param("rawPayload") String rawPayload);

    @Modifying
    @Query(value = """
            UPDATE provider_callback_inbox
            SET review_required = TRUE, review_reason = :reason
            WHERE provider_transaction_id = :providerTransactionId
            """, nativeQuery = true)
    void markForReview(@Param("providerTransactionId") String providerTransactionId,
                       @Param("reason") String reason);

    @Modifying
    @Query(value = "UPDATE provider_callback_inbox SET processed_at = CURRENT_TIMESTAMP WHERE provider_transaction_id = :providerTransactionId", nativeQuery = true)
    void markProcessed(@Param("providerTransactionId") String providerTransactionId);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM provider_callback_inbox WHERE provider_transaction_id = :providerTransactionId AND processed_at IS NOT NULL)", nativeQuery = true)
    boolean isProcessed(@Param("providerTransactionId") String providerTransactionId);
}
