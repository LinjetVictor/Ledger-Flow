CREATE TABLE provider_statement_transactions (
    id UUID PRIMARY KEY,
    provider_transaction_id VARCHAR(128) NOT NULL UNIQUE,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    phone_number VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    matched_payment_id UUID REFERENCES payments(id),
    match_type VARCHAR(16),
    imported_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE reconciliation_breaks (
    id UUID PRIMARY KEY,
    break_key VARCHAR(200) NOT NULL UNIQUE,
    category VARCHAR(32) NOT NULL CHECK (category IN ('MISSING_IN_LEDGER', 'MISSING_AT_PROVIDER', 'AMOUNT_MISMATCH', 'DUPLICATE', 'TIMING_DIFFERENCE')),
    statement_transaction_id UUID REFERENCES provider_statement_transactions(id),
    payment_id UUID REFERENCES payments(id),
    detail VARCHAR(500) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    resolved_journal_entry_id UUID REFERENCES journal_entries(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMPTZ
);

CREATE INDEX idx_statement_transactions_matched_payment ON provider_statement_transactions(matched_payment_id);
CREATE INDEX idx_reconciliation_breaks_status ON reconciliation_breaks(status, created_at);
