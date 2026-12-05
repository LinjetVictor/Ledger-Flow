package com.ledgerflow.reconciliation.application;

import com.ledgerflow.reconciliation.domain.ReconciliationBreak;
import com.ledgerflow.reconciliation.domain.ReconciliationBreakCategory;
import com.ledgerflow.reconciliation.domain.ReconciliationBreakRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class ReconciliationBreakService {
    private final ReconciliationBreakRepository breaks;

    ReconciliationBreakService(ReconciliationBreakRepository breaks) {
        this.breaks = breaks;
    }

    void record(String key, ReconciliationBreakCategory category, UUID statementId, UUID paymentId, String detail) {
        if (breaks.findByBreakKey(key).isEmpty()) {
            breaks.save(new ReconciliationBreak(UUID.randomUUID(), key, category, statementId, paymentId, detail));
        }
    }
}
