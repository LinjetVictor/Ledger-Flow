CREATE TABLE payments (
    id UUID PRIMARY KEY,
    merchant_reference VARCHAR(128) NOT NULL UNIQUE,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    phone_number VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('INITIATED', 'PENDING', 'SUCCEEDED', 'FAILED', 'TIMED_OUT')),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE provider_callback_inbox (
    id UUID PRIMARY KEY,
    provider_transaction_id VARCHAR(128) NOT NULL UNIQUE,
    payment_id UUID NOT NULL REFERENCES payments(id),
    event_status VARCHAR(16) NOT NULL,
    raw_payload TEXT NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,
    review_required BOOLEAN NOT NULL DEFAULT FALSE,
    review_reason VARCHAR(500)
);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(128) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ
);

CREATE INDEX idx_payments_status ON payments(status);
CREATE INDEX idx_callback_inbox_payment_id ON provider_callback_inbox(payment_id);
CREATE INDEX idx_outbox_events_unpublished ON outbox_events(created_at) WHERE published_at IS NULL;

