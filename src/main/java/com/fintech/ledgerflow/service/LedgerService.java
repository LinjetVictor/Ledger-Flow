package com.fintech.ledgerflow.service;


import com.fintech.ledgerflow.application.CreateJournalEntry;
import com.fintech.ledgerflow.application.PostingRequest;
import com.fintech.ledgerflow.entity.JournalEntry;
import com.fintech.ledgerflow.entity.Posting;
import com.fintech.ledgerflow.exception.LedgerValidationException;
import com.fintech.ledgerflow.repository.JournalEntryRepository;
import com.fintech.ledgerflow.repository.PostingRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class LedgerService {

    private final JournalEntryRepository journalEntries;
    private final PostingRepository postings;

    public LedgerService(JournalEntryRepository journalEntries, PostingRepository postings) {
        this.journalEntries = journalEntries;
        this.postings = postings;
    }

    @Transactional
    public UUID post(CreateJournalEntry command) {
        validate(command);

        return journalEntries.findByIdempotencyKey(command.idempotencyKey())
                .map(JournalEntry::getId)
                .orElseGet(() -> createEntry(command));
    }

    private UUID createEntry(CreateJournalEntry command) {
        UUID entryId = UUID.randomUUID();
        journalEntries.save(new JournalEntry(entryId, command.idempotencyKey(), command.description()));
        postings.saveAll(command.postings().stream()
                .map(posting -> new Posting(UUID.randomUUID(), entryId, posting.accountId(), posting.amount()))
                .toList());
        return entryId;
    }

    private void validate(CreateJournalEntry command) {
        if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
            throw new LedgerValidationException("An idempotency key is required");
        }
        List<PostingRequest> entryPostings = command.postings();
        if (entryPostings == null || entryPostings.size() < 2) {
            throw new com.fintech.ledgerflow.exception.LedgerValidationException("A journal entry requires at least two postings");
        }
        if (entryPostings.stream().anyMatch(posting -> posting.accountId() == null || posting.amount() == 0)) {
            throw new LedgerValidationException("Each posting needs an account and a non-zero amount");
        }
        long total;
        try {
            total = entryPostings.stream().mapToLong(PostingRequest::amount).reduce(Math::addExact).orElseThrow();
        } catch (ArithmeticException exception) {
            throw new LedgerValidationException("Posting total is outside supported range");
        }
        if (total != 0) {
            throw new com.fintech.ledgerflow.exception.LedgerValidationException("Journal entries must balance to zero");
        }
    }
}
