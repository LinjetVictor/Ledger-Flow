package com.fintech.ledgerflow.ledger.application;

import java.util.List;
import java.util.UUID;

import com.fintech.ledgerflow.ledger.domain.JournalEntry;
import com.fintech.ledgerflow.ledger.domain.JournalEntryRepository;
import com.fintech.ledgerflow.ledger.domain.Posting;
import com.fintech.ledgerflow.ledger.domain.PostingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerService {

    private final JournalEntryRepository journalEntries;
    private final PostingRepository postings;

    public LedgerService(JournalEntryRepository journalEntries, PostingRepository postings) {
        this.journalEntries = journalEntries;
        this.postings = postings;
    }

    @Transactional
    public UUID post(com.ledgerflow.ledger.application.CreateJournalEntryCommand command) {
        validate(command);

        return journalEntries.findByIdempotencyKey(command.idempotencyKey())
                .map(JournalEntry::getId)
                .orElseGet(() -> createEntry(command));
    }

    private UUID createEntry(com.ledgerflow.ledger.application.CreateJournalEntryCommand command) {
        UUID entryId = UUID.randomUUID();
        journalEntries.save(new JournalEntry(entryId, command.idempotencyKey(), command.description()));
        postings.saveAll(command.postings().stream()
                .map(posting -> new Posting(UUID.randomUUID(), entryId, posting.accountId(), posting.amountMinor()))
                .toList());
        return entryId;
    }

    private void validate(com.ledgerflow.ledger.application.CreateJournalEntryCommand command) {
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
            throw new LedgerValidationException("An idempotency key is required");
        }
        List<PostingRequest> entryPostings = command.postings();
        if (entryPostings == null || entryPostings.size() < 2) {
            throw new LedgerValidationException("A journal entry requires at least two postings");
        }
        if (entryPostings.stream().anyMatch(posting -> posting.accountId() == null || posting.amountMinor() == 0)) {
            throw new LedgerValidationException("Each posting needs an account and a non-zero amount");
        }
        long total;
        try {
            total = entryPostings.stream().mapToLong(PostingRequest::amountMinor).reduce(Math::addExact).orElseThrow();
        } catch (ArithmeticException exception) {
            throw new LedgerValidationException("Posting total is outside supported range");
        }
        if (total != 0) {
            throw new LedgerValidationException("Journal entries must balance to zero");
        }
    }
}
