package com.ledgerflow.payment.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    @Query(value = """
            WITH claimable AS (
                SELECT id FROM outbox_events
                WHERE published_at IS NULL
                  AND (locked_until IS NULL OR locked_until < :now)
                ORDER BY created_at
                FOR UPDATE SKIP LOCKED
                LIMIT :batchSize
            )
            UPDATE outbox_events event
            SET locked_by = :workerId, locked_until = :lockedUntil
            FROM claimable
            WHERE event.id = claimable.id
            RETURNING event.*
            """, nativeQuery = true)
    List<OutboxEvent> claimUnpublished(@Param("workerId") String workerId,
                                       @Param("now") Instant now,
                                       @Param("lockedUntil") Instant lockedUntil,
                                       @Param("batchSize") int batchSize);

    @Modifying
    @Query(value = """
            UPDATE outbox_events
            SET published_at = :publishedAt, locked_by = NULL, locked_until = NULL
            WHERE id = :eventId AND locked_by = :workerId AND published_at IS NULL
            """, nativeQuery = true)
    int markPublished(@Param("eventId") UUID eventId,
                      @Param("workerId") String workerId,
                      @Param("publishedAt") Instant publishedAt);

    @Modifying
    @Query(value = """
            UPDATE outbox_events
            SET locked_by = NULL, locked_until = NULL
            WHERE id = :eventId AND locked_by = :workerId AND published_at IS NULL
            """, nativeQuery = true)
    int releaseClaim(@Param("eventId") UUID eventId, @Param("workerId") String workerId);
}
