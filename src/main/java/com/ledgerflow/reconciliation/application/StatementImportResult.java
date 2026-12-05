package com.ledgerflow.reconciliation.application;

public enum StatementImportResult {
    EXACT_MATCH,
    FUZZY_MATCH,
    DUPLICATE,
    BREAK_RECORDED
}
