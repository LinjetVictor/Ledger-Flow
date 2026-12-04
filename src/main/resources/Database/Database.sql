CREATE TABLE accounts (
        id         UUID PRIMARY KEY,
        code       VARCHAR(64)  NOT NULL UNIQUE,
        name       VARCHAR(255) NOT NULL,
        created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE journal_entries (
        id              UUID PRIMARY KEY,
        idempotency_key VARCHAR(128) NOT NULL UNIQUE,
        description     VARCHAR(500) NOT NULL,
        created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE postings (
         id               UUID PRIMARY KEY,
         journal_entry_id UUID        NOT NULL REFERENCES journal_entries (id),
         account_id       UUID        NOT NULL REFERENCES accounts (id),
         amount_minor     BIGINT      NOT NULL CHECK (amount_minor <> 0),
         created_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_postings_journal_entry_id ON postings (journal_entry_id);
CREATE INDEX idx_postings_account_id ON postings (account_id);

-- Deferred so the final posting in a multi-posting entry can make it balance.
CREATE OR REPLACE FUNCTION assert_journal_entry_balances()
RETURNS TRIGGER AS $$
DECLARE
entry_id UUID;
BEGIN
    entry_id := CASE
        WHEN TG_OP = 'DELETE' THEN OLD.journal_entry_id
        ELSE NEW.journal_entry_id
END;
    IF EXISTS (
        SELECT 1
        FROM postings
        WHERE journal_entry_id = entry_id
        GROUP BY journal_entry_id
        HAVING SUM(amount_minor) <> 0
    ) THEN
        RAISE EXCEPTION 'Journal entry % is not balanced', entry_id;
END IF;
RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION assert_journal_entry_has_balanced_postings()
RETURNS TRIGGER AS $$
DECLARE
posting_count INTEGER;
    posting_total BIGINT;
BEGIN
SELECT COUNT(*), COALESCE(SUM(amount_minor), 0)
INTO posting_count, posting_total
FROM postings
WHERE journal_entry_id = NEW.id;

IF posting_count < 2 OR posting_total <> 0 THEN
        RAISE EXCEPTION 'Journal entry % must contain at least two balanced postings', NEW.id;
END IF;
RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER journal_entry_must_balance
AFTER INSERT OR UPDATE OR DELETE ON postings
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION assert_journal_entry_balances();

CREATE CONSTRAINT TRIGGER journal_entry_requires_balanced_postings
AFTER INSERT ON journal_entries
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION assert_journal_entry_has_balanced_postings();

-- Ledger history is append-only. Migrations run under an owner role; the
-- application role should be granted INSERT/SELECT only on these tables.
REVOKE UPDATE, DELETE ON accounts, journal_entries, postings FROM PUBLIC;
