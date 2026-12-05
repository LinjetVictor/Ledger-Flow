CREATE TABLE payment_recovery_attempts (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL REFERENCES payments(id),
    outcome VARCHAR(32) NOT NULL CHECK (outcome IN ('RESOLVED', 'STILL_PENDING', 'PROVIDER_UNAVAILABLE', 'ERROR')),
    detail VARCHAR(500),
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payment_recovery_attempts_payment_id ON payment_recovery_attempts(payment_id, attempted_at DESC);
