package com.ledgerflow.ledger.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ledgerflow.ledger.domain.JournalEntry;
import com.ledgerflow.ledger.domain.JournalEntryRepository;
import com.ledgerflow.ledger.domain.PostingRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock
    private JournalEntryRepository journalEntries;
    @Mock
    private PostingRepository postings;
    @InjectMocks
    private LedgerService service;

    @Test
    void returnsExistingEntryForRepeatedIdempotencyKey() {
        UUID existingId = UUID.randomUUID();
        when(journalEntries.findByIdempotencyKey("payment-123"))
                .thenReturn(Optional.of(new JournalEntry(existingId, "payment-123", "Payment")));

        UUID result = service.post(balancedCommand("payment-123"));

        assertThat(result).isEqualTo(existingId);
        verify(journalEntries, never()).save(any());
        verify(postings, never()).saveAll(any());
    }

    @Test
    void rejectsUnbalancedEntriesBeforeWriting() {
        CreateJournalEntryCommand command = new CreateJournalEntryCommand("payment-124", "Payment",
                List.of(new PostingRequest(UUID.randomUUID(), 100), new PostingRequest(UUID.randomUUID(), -99)));

        assertThatThrownBy(() -> service.post(command))
                .isInstanceOf(LedgerValidationException.class)
                .hasMessageContaining("balance");
        verify(journalEntries, never()).save(any());
    }

    private CreateJournalEntryCommand balancedCommand(String key) {
        return new CreateJournalEntryCommand(key, "Payment",
                List.of(new PostingRequest(UUID.randomUUID(), 100), new PostingRequest(UUID.randomUUID(), -100)));
    }
}
