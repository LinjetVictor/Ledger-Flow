package com.ledgerflow.reconciliation.domain;

public enum ReconciliationBreakCategory {
    MISSING_IN_LEDGER,
    MISSING_AT_PROVIDER,
    AMOUNT_MISMATCH,
    DUPLICATE,
    TIMING_DIFFERENCE

}
