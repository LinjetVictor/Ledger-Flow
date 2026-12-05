package com.ledgerflow.payment.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.payment.domain.OutboxEvent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherJobTest {
    @Mock private OutboxClaimService claims;
    @Mock private OutboxPublicationService publication;
    @Mock private EventPublisher publisher;

    @Test
    void publishesClaimedEventThenMarksItPublished() {
        OutboxEvent event = event();
        when(claims.claim(anyString(), any(), any(), anyInt())).thenReturn(List.of(event));

        job().publishPendingEvents();

        verify(publisher).publish(event);
        verify(publication).markPublished(org.mockito.ArgumentMatchers.eq(event.getId()), anyString(), any());
        verify(publication, never()).releaseClaim(any(), anyString());
    }

    @Test
    void releasesClaimWhenDeliveryFailsSoTheEventCanRetry() {
        OutboxEvent event = event();
        when(claims.claim(anyString(), any(), any(), anyInt())).thenReturn(List.of(event));
        doThrow(new IllegalStateException("broker unavailable")).when(publisher).publish(event);

        job().publishPendingEvents();

        verify(publication).releaseClaim(org.mockito.ArgumentMatchers.eq(event.getId()), anyString());
        verify(publication, never()).markPublished(any(), anyString(), any());
    }

    @Test
    void doesNothingWhenNoEventsAreClaimable() {
        when(claims.claim(anyString(), any(), any(), anyInt())).thenReturn(List.of());

        job().publishPendingEvents();

        verify(publisher, never()).publish(any());
        verify(publication, never()).markPublished(any(), anyString(), any());
    }

    private OutboxPublisherJob job() {
        return new OutboxPublisherJob(claims, publication, publisher,
                new OutboxPublisherProperties(50, Duration.ofMinutes(1)),
                Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC));
    }

    private OutboxEvent event() {
        return new OutboxEvent(UUID.randomUUID(), "PAYMENT", UUID.randomUUID(), "payment.succeeded", "{}");
    }
}
