ALTER TABLE outbox_events
    ADD COLUMN locked_by VARCHAR(128),
    ADD COLUMN locked_until TIMESTAMPTZ;

CREATE INDEX idx_outbox_events_claimable
    ON outbox_events(created_at)
    WHERE published_at IS NULL;
