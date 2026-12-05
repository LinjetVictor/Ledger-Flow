# LedgerFlow

LedgerFlow is a resilient Spring Boot backend for mobile-money collection. It models an M-Pesa/Daraja-style integration and is built to remain correct when provider callbacks are duplicated, missing, delayed, out of order, or processed concurrently.

Its core path is intentionally financial-first: a provider-confirmed payment becomes one immutable double-entry settlement entry, and downstream notification is made reliable through a transactional outbox.

## Contents

- [Architecture](#architecture)
- [Implemented capabilities](#implemented-capabilities)
- [Financial invariants](#financial-invariants)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [API reference](#api-reference)
- [Callback security](#callback-security)
- [Database and migrations](#database-and-migrations)
- [Scheduled jobs](#scheduled-jobs)
- [Testing](#testing)
- [Operations](#operations)
- [Project layout](#project-layout)
- [Remaining roadmap](#remaining-roadmap)

## Live payment-flow verification

The core flow has been verified locally against PostgreSQL:

```text
Create PENDING payment -> receive SUCCEEDED callback -> one journal entry -> two postings -> balance zero
```

The same provider callback returns `DUPLICATE` when resent and produces no additional settlement. Failed callbacks transition the payment to `FAILED` without a journal entry. See [LIVE_TESTING.md](LIVE_TESTING.md) for copy-ready PowerShell commands and SQL assertions covering successful, duplicate, failed, timed-out, and out-of-order callback cases.

## Architecture

```text
Mobile-money provider
       |
       | signed callback
       v
Callback authentication --> callback inbox --> payment state machine
                                                |
                                                | SUCCEEDED only
                                                v
                                  idempotent double-entry settlement
                                                |
                                                +--> transactional outbox --> event publisher

Provider statement import --> reconciliation matcher --> reconciliation breaks
                                                     |
                                                     v
                                      adjustment/reversing journal entry
```

The components are separated by reliability boundary: callback receipt, payment state, ledger posting, downstream delivery, and reconciliation each have durable state and an audit trail.

## Implemented capabilities

### Ledger

- Integer `BIGINT` minor-unit amounts; no floating-point money.
- Journal-entry idempotency keys enforced by a unique database constraint.
- At least two non-zero postings per entry.
- Service validation plus a deferred PostgreSQL constraint trigger requiring every entry to sum to zero at commit.
- Append-only protections: ordinary database roles have `UPDATE` and `DELETE` revoked for `accounts`, `journal_entries`, and `postings`.
- Corrections are made by new adjustment/reversing entries, never updates to financial history.

### Payment callbacks and lifecycle

- Explicit state machine:

  ```text
  INITIATED -> PENDING -> SUCCEEDED | FAILED | TIMED_OUT
  ```

- Callback inbox with a unique provider transaction ID prevents double application.
- A persisted-but-unprocessed callback is safely retried; an already processed callback returns `DUPLICATE`.
- Illegal transitions and unknown payments are retained and marked for review.
- Payment rows are pessimistically locked during callback processing; JPA versioning is an additional lost-update safeguard.
- A successful payment creates one settlement entry between configured clearing and receipts accounts. The ledger idempotency key is `provider-callback:<provider transaction ID>`.
- Failed and timed-out payments do not create settlements.

### Missing-callback recovery

- A scheduled job finds payments pending beyond a configurable age.
- `ProviderStatusClient` provides the integration boundary for an authoritative provider status lookup.
- Terminal provider results are routed through the same callback pipeline, retaining inbox, state-machine, ledger, and outbox guarantees.
- Recovery attempts are persisted as resolved, still pending, provider unavailable, or error.

The opt-in `MpesaProviderStatusClient` implements an M-Pesa/Daraja-style provider gateway with OAuth token caching, configurable base URL and endpoint paths, connect/read timeouts, correlation IDs, and common status mapping. Validate its request and response mapping against the exact provider contract before production use.

### Transactional outbox

- Payment state and an `outbox_events` record are written in the same database transaction.
- Multiple workers safely claim events with PostgreSQL `FOR UPDATE SKIP LOCKED`.
- Claims have a worker owner and expiry lease.
- `published_at` is set only after successful transport delivery.
- Failures release the claim for a later retry; expiry recovers events after worker failure.
- `EventPublisher` is a transport boundary. `LoggingEventPublisher` is the safe development default; implement Kafka, RabbitMQ, or webhook delivery for production.

### Reconciliation

- Imports provider-statement transactions into a durable staging table.
- Matches exact provider transaction ID first, then amount + phone number + configurable time window.
- Persists the following break categories:
  - `MISSING_IN_LEDGER`
  - `MISSING_AT_PROVIDER`
  - `AMOUNT_MISMATCH`
  - `DUPLICATE`
  - `TIMING_DIFFERENCE`
- An hourly scan flags old successful internal payments without a matched provider statement.
- Break resolution posts a new, idempotent balanced adjustment journal entry; no historical posting is edited.

### Security and observability

- Optional raw-body HMAC-SHA256 callback verification with timestamp replay protection.
- Authentication occurs before request parsing or inbox persistence.
- Micrometer counters for accepted and rejected provider callbacks.
- Spring Actuator health, info, and metrics endpoints.
- RFC 7807 `ProblemDetail` responses for invalid signatures, validation failures, and ledger rejections.

## Financial invariants

| Invariant | Enforcement |
| --- | --- |
| A journal entry balances | Application validation plus deferred PostgreSQL trigger |
| A ledger write is not duplicated | Unique journal idempotency key |
| A provider callback is not applied twice | Unique inbox ID and processed marker |
| A successful callback settles once | Provider transaction ID is the ledger idempotency key |
| Payment state moves legally | Explicit state machine |
| State and downstream event agree | Transactional outbox |
| Outbox delivery can recover | Lease-based claims and retry |
| Accounting history stays auditable | Append-only tables and adjustment entries |

## Quick start

### Prerequisites

- Java 21+
- Maven 3.9+
- PostgreSQL 16+
- Docker Desktop, optionally, for Testcontainers integration tests

### Database setup

Create a PostgreSQL database and application user. The local defaults are:

```text
DATABASE_URL=jdbc:postgresql://localhost:5432/ledgerflow
DATABASE_USERNAME=ledgerflow
DATABASE_PASSWORD=ledgerflow
```

Override credentials outside local development:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/ledgerflow"
$env:DATABASE_USERNAME = "ledgerflow"
$env:DATABASE_PASSWORD = "<local-password>"
```

Run the service:

```powershell
mvn spring-boot:run
```

Flyway applies schema migrations automatically, including V6 which creates the default settlement accounts. Check health:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

V6 creates `MPESA_CLEARING` and `CUSTOMER_RECEIPTS`. If settlement account codes are changed under `ledger.settlement`, seed replacement accounts through a controlled migration before accepting successful callbacks.

## Configuration

All durations are ISO-8601 values.

| Property | Default | Purpose |
| --- | --- | --- |
| `ledger.settlement.clearing-account-code` | `MPESA_CLEARING` | Settlement-side account code |
| `ledger.settlement.receipts-account-code` | `CUSTOMER_RECEIPTS` | Counter-posting account code |
| `payment.recovery.pending-threshold` | `PT15M` | Pending age before recovery |
| `payment.recovery.fixed-delay` | `PT5M` | Recovery schedule |
| `outbox.publisher.fixed-delay` | `PT10S` | Publisher schedule |
| `outbox.publisher.batch-size` | `50` | Events claimed per run |
| `outbox.publisher.lease-duration` | `PT1M` | Worker event-lease duration |
| `reconciliation.match-window` | `PT2H` | Fuzzy match window |
| `reconciliation.provider-statement-grace-period` | `PT24H` | Age before missing-provider break |
| `provider.callback-auth.enabled` | `false` | Enables callback HMAC authentication |
| `provider.callback-auth.replay-window` | `PT5M` | Maximum accepted callback age |

The production profile enables callback authentication and requires `PROVIDER_CALLBACK_HMAC_SECRET`.

## API reference

All amounts are integer minor units. Select one scale convention for the provider adapter and ledger, then apply it consistently.

### Create payment

`POST /api/v1/payments`

```json
{
  "merchantReference": "ORDER-2026-0001",
  "amountMinor": 1500,
  "phoneNumber": "254700000000"
}
```

Returns `201 Created`:

```json
{
  "id": "7fc2f465-c2f3-40bf-89d3-277d0e7a08f2",
  "status": "PENDING"
}
```

### Get payment status

`GET /api/v1/payments/{paymentId}`

Example response:

```json
{
  "id": "7fc2f465-c2f3-40bf-89d3-277d0e7a08f2",
  "status": "SUCCEEDED",
  "amountMinor": 1500
}
```

An unknown payment returns `404 Not Found` as an RFC 7807 problem response.

### Provider callback

`POST /api/v1/provider/callbacks`

```json
{
  "providerTransactionId": "MPE123ABC",
  "paymentId": "7fc2f465-c2f3-40bf-89d3-277d0e7a08f2",
  "status": "SUCCEEDED"
}
```

Possible results: `APPLIED`, `DUPLICATE`, or `FLAGGED_FOR_REVIEW`.

### Import provider statement transaction

`POST /api/v1/reconciliation/statements`

```json
{
  "providerTransactionId": "MPE123ABC",
  "amountMinor": 1500,
  "phoneNumber": "254700000000",
  "occurredAt": "2026-12-05T09:32:14Z"
}
```

Results: `EXACT_MATCH`, `FUZZY_MATCH`, `DUPLICATE`, or `BREAK_RECORDED`.

### Resolve a reconciliation break

`POST /api/v1/reconciliation/breaks/{breakId}/resolve`

```json
{
  "debitAccountId": "c50ac508-3e90-463f-9e5c-7f523ecf4b68",
  "creditAccountId": "889e5509-e5a3-4e7a-96eb-0f9fc3d7fbd5",
  "amountMinor": 1500,
  "description": "Provider statement correction approved by finance"
}
```

The new ledger entry uses `reconciliation-break:<breakId>` as its idempotency key.

### Operational endpoints

| Endpoint | Purpose |
| --- | --- |
| `GET /api/v1/health` | Application health payload |
| `GET /actuator/health` | Actuator health |
| `GET /actuator/metrics` | Metric catalogue |
| `GET /actuator/metrics/ledgerflow.provider.callbacks.accepted` | Accepted-callback counter |
| `GET /actuator/metrics/ledgerflow.provider.callbacks.rejected` | Rejected-callback counter |

## Callback security

In production, set:

```powershell
$env:PROVIDER_CALLBACK_AUTH_ENABLED = "true"
$env:PROVIDER_CALLBACK_HMAC_SECRET = "replace-with-a-long-random-secret"
```

Required headers:

```text
X-Provider-Timestamp: <Unix timestamp in seconds>
X-Provider-Signature: <hex digest>
```

The digest is:

```text
hex(HMAC_SHA256(secret, "<timestamp>.<exact raw request body>"))
```

Missing, malformed, stale, or invalid signatures receive `401 Unauthorized` before the payload is parsed or persisted. Store and rotate the secret through a secret manager, never source control.

## Database and migrations

Flyway migrations live in `src/main/resources/db/migration`.

| Migration | Responsibility |
| --- | --- |
| `V1__create_ledger.sql` | Accounts, journal entries, postings, balance triggers, append-only permissions |
| `V2__create_payment_callback_pipeline.sql` | Payments, callback inbox, outbox |
| `V3__create_payment_recovery_attempts.sql` | Recovery audit trail |
| `V4__add_outbox_delivery_leases.sql` | Outbox worker ownership and leases |
| `V5__create_reconciliation_tables.sql` | Provider statements and reconciliation breaks |
| `V6__seed_default_settlement_accounts.sql` | Default M-Pesa clearing and customer-receipts accounts |

Run migrations with a controlled owner/migration role. In production, grant the application role only the minimum privileges it requires; validate this explicitly during deployment.

## Scheduled jobs

| Worker | Default schedule | Disable property | Responsibility |
| --- | --- | --- | --- |
| Pending recovery | Every 5 minutes | `payment.recovery.enabled=false` | Resolves overdue pending payments from provider status |
| Outbox publisher | Every 10 seconds | `outbox.publisher.enabled=false` | Claims, delivers, and marks events published |
| Missing-provider reconciliation | Every hour | `reconciliation.missing-provider-enabled=false` | Flags old successful payments absent from statements |

## Testing

Run the fast suite:

```powershell
mvn test
```

Unit coverage includes ledger validation/idempotency, state transitions, callback duplicate behavior, settlement construction, recovery results, outbox retry behavior, reconciliation classes, and HMAC authentication.

PostgreSQL integration tests use Testcontainers:

```powershell
mvn "-Dtest=PostgresLedgerFlowIntegrationTest" test
```

These tests cover Flyway-backed startup, deferred database balance enforcement, duplicate successful settlement, and competing outbox claims. Docker must be running. The class is intentionally skipped when Docker is unavailable.

## Operations

Use structured log collection and alert on rejected callbacks, review-required callbacks, provider recovery outages, outbox retry volume, growing unpublished event count, and open reconciliation breaks by category.

Recommended deployment controls:

- PostgreSQL only for production; do not use H2.
- TLS at the edge, provider callback IP restrictions or mTLS where supported.
- Secret injection through a vault or platform secret manager.
- Backup and restore drills for PostgreSQL.
- Health/readiness probes, resource limits, and dashboards before multi-instance deployment.
- Database migration, application, and read-only reporting roles separated by least privilege.

## Project layout

```text
src/main/java/com/ledgerflow
├── ledger/             # accounts, journal entries, postings, ledger service
├── payment/            # callbacks, lifecycle, recovery, settlement, outbox
├── reconciliation/     # statement import, matching, breaks, resolutions
├── health/             # health endpoint
└── shared/             # API error handling

src/main/resources
├── application.yml
├── application-dev.yml
├── application-prod.yml
└── db/migration/       # versioned Flyway PostgreSQL migrations
```

## Remaining roadmap

The core reliability path is implemented. These remain before a production launch.

### Provider and transport integrations

- Validate the configurable M-Pesa/Daraja-style status adapter against the exact provider contract. The included adapter performs OAuth token retrieval, caches tokens, applies HTTP timeouts, sends correlation IDs, and maps common status values, but provider-specific request fields and asynchronous status flows may require an adapter extension.
- Implement provider payment initiation and tie its result to merchant references.
- Replace `LoggingEventPublisher` with a production Kafka, RabbitMQ, or webhook adapter and document consumer idempotency.
- Add provider callback IP allowlisting or mutual TLS if supported.

### Reconciliation workflow

- Add CSV/file statement ingestion, validation, batch summaries, and failure reporting.
- Add listing, filtering, assignment, notes, attachments, and approval workflow for reconciliation breaks.
- Expand matching with receipt/reference normalization, configurable scoring, and a finance-controlled fuzzy-match policy.
- Add finance-role authorization and four-eyes approval for material adjustment entries.

### Accounting controls and reporting

- Add a chart-of-accounts bootstrap migration and account classifications.
- Formalize debit/credit conventions by account type.
- Implement reversal workflows, accounting periods, close controls, and account/journal-search reporting APIs.
- Finalize dedicated production roles, grants, and migration-role separation.

### Production readines

- Add Spring Security for internal users and administration APIs.
- Add JSON structured logging, distributed tracing, dashboards, alert rules, and SLOs.
- Add Docker Compose/Kubernetes deployment manifests and CI/CD quality gates.
- Add API rate limiting, body-size limits, backup/restore runbooks, and disaster-recovery drills.
- Execute Testcontainers tests in CI with Docker available.
- Add true concurrent callback/multi-worker outbox integration tests, property-based out-of-order event tests, and hot-account performance benchmarks.
