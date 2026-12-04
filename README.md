# LedgerFlow

LedgerFlow receives mobile-money payment events, posts immutable double-entry journal entries, and reconciles internal records with provider statements.

## Run

Requires Java 21, Maven 3.9+, and PostgreSQL 16+.

Create a database and user named `ledgerflow`, or set `DATABASE_URL`,
`DATABASE_USERNAME`, and `DATABASE_PASSWORD`. Flyway applies the ledger schema
automatically at startup.

```powershell
mvn spring-boot:run
```

The baseline API is available at `http://localhost:8080`.

- `GET /api/v1/health`
- `GET /actuator/health`

## Package layout

- `ledger` — immutable journal entries, postings, and account behaviour
- `payment` — payment state machine and provider callback handling
- `reconciliation` — statement matching and break resolution
- `shared` — cross-cutting errors and API support

## Payment callback baseline

`POST /api/v1/payments` opens a payment in `PENDING`. Provider events arrive at
`POST /api/v1/provider/callbacks`. Each callback is committed to a unique inbox
record before it is processed. Valid transitions produce an outbox event in the
same transaction; illegal transitions are retained and flagged for review.

For a successful callback, LedgerFlow posts a balanced settlement entry before
marking the payment successful. The entry uses `provider-callback:<provider transaction ID>`
as its idempotency key and posts between the configured `MPESA_CLEARING` and
`CUSTOMER_RECEIPTS` accounts.

## Ledger guarantees in the baseline

- Journal entries use an idempotency key with a unique database constraint.
- Postings use integer minor units and must be non-zero.
- The service rejects unbalanced entries before writing; a deferred PostgreSQL
  constraint trigger verifies the posting sum is zero again at commit.
- `journal_entries` and `postings` are append-only for ordinary database roles.
