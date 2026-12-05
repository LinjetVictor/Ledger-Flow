package com.ledgerflow.reconciliation.application;

import com.ledgerflow.ledger.application.CreateJournalEntryCommand;
import com.ledgerflow.ledger.application.LedgerService;
import com.ledgerflow.ledger.application.PostingRequest;
import com.ledgerflow.reconciliation.domain.ReconciliationBreak;
import com.ledgerflow.reconciliation.domain.ReconciliationBreakRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class ReconciliationResolutionService {
    private final ReconciliationBreakRepository breaks;
    private final LedgerService ledger;
    private final Clock clock;

    @Autowired
    public ReconciliationResolutionService(ReconciliationBreakRepository breaks, LedgerService ledger) {
        this(breaks, ledger, Clock.systemUTC());
    }

    ReconciliationResolutionService(ReconciliationBreakRepository breaks, LedgerService ledger, Clock clock) {
        this.breaks = breaks;
        this.ledger = ledger;
        this.clock = clock;
    }

    @Transactional
    public UUID resolveWithAdjustment(UUID breakId, UUID debitAccountId, UUID creditAccountId, long amountMinor, String description) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("Adjustment amount must be positive");
        }
        ReconciliationBreak reconciliationBreak = breaks.findById(breakId)
                .orElseThrow(() -> new IllegalArgumentException("Reconciliation break %s does not exist".formatted(breakId)));
        UUID entryId = ledger.post(new CreateJournalEntryCommand(
                "reconciliation-break:" + breakId, description,
                List.of(new PostingRequest(debitAccountId, amountMinor), new PostingRequest(creditAccountId, -amountMinor))));
        reconciliationBreak.resolve(entryId, clock.instant());
        return entryId;
    }
}
