# Architecture

## System overview

```
┌────────────────┐      HTTPS/JSON, JWT       ┌──────────────────────┐      JDBC       ┌────────────┐
│  React + Vite   │ ─────────────────────────▶ │  Spring Boot 3 API   │ ──────────────▶ │ PostgreSQL │
│  (Tailwind CSS)  │ ◀───────────────────────── │  (Java 17)            │ ◀────────────── │            │
└────────────────┘                             └──────────┬───────────┘                 └────────────┘
                                                            │
                                                            ▼
                                                 ┌──────────────────────┐
                                                 │ AiProvider interface  │
                                                 │  - MockAiProvider     │  (default)
                                                 │  - OllamaAiProvider   │  (local LLM)
                                                 └──────────────────────┘
```

Three tiers, no message queue or async job runner — the dataset size (thousands of rows, not
millions) and the hackathon time budget don't justify that complexity. CSV ingestion and
validation run synchronously inside the upload HTTP request; a production version handling
much larger tapes would move that to a background job with progress polling.

## Data model

Ten core tables plus a `validation_rule_config` catalog (see `backend/src/main/resources/db/migration/V1__init_schema.sql`
for full DDL):

| Table | Purpose |
|---|---|
| `users` | The 3 roles: `DATA_OPERATOR`, `REVIEWER`, `DATA_CONSUMER`. |
| `uploaded_files` | One row per CSV upload, with row counts and a SHA-256 checksum of the file bytes. |
| `loans` | The **current, normalized** view of each loan (one row per `loan_id`). |
| `source_lineage` | **Every raw row ever imported**, success or failure, with the exact original string values, which file/row it came from, and (if imported) a link to the resulting `loans` row. This is what "preserve source-file lineage" means concretely. |
| `validation_rule_config` | The rule catalog: code, description, default severity, enabled flag. The engine reads this at evaluation time, so toggling a rule or its severity is a data change, not a deploy. |
| `validation_results` | Outcome of **every** rule run against **every** loan — passes *and* failures — for a full explainable trail, not just a list of errors. |
| `exceptions` | One open workflow item per loan with failures. Re-validation on the same loan updates the existing open exception rather than spawning duplicates. |
| `review_comments` | Full reviewer action history: comments, field edits (with old/new value), approvals, rejections, correction requests. |
| `ai_recommendations` | Every AI call, logged **before** a reviewer acts on it: prompt, model, response, suggested field/value, and a `reviewer_decision` that starts `PENDING` and can only become `ACCEPTED` / `REJECTED` / `EDITED` through an explicit reviewer action. |
| `verified_loans` | The final trusted record: canonical JSON snapshot, validation summary, links back to the approving review comment and any accepted AI recommendation, verifier, timestamp, and SHA-256 hash. |
| `audit_logs` | Append-only trail of every meaningful event across the whole system, keyed to a loan where applicable. |

### Why `source_lineage` doesn't overwrite `loans` from `servicer_update.csv`

The problem statement lists "conflicting values between sources" as an intentional data issue to
detect, and Module D asks the AI to "compare conflicting records and recommend reliable values."
If ingestion silently overwrote the loan tape's values with the servicer update's values (or vice
versa), there would be nothing left to compare or recommend on — the conflict would already be
gone. Instead:

- `loan_tape.csv` is the only file that writes to `loans` directly.
- `servicer_update.csv` is stored **only** in `source_lineage`, tagged `SERVICER_UPDATE`.
- The `CONFLICTING_SOURCE_VALUES` validation rule compares the canonical `loans` row against the
  most recent `SERVICER_UPDATE` lineage row for that `loan_id` and raises a failure when they
  disagree on `current_balance` or `payment_status`.
- A reviewer resolves the conflict explicitly, either by using the AI's "Compare conflict"
  recommendation as input to a manual field edit, or by editing the field directly.

This trades a bit of ingestion simplicity for the traceability the audit-trail requirement
actually asks for.

## Validation engine

Each of the 18 rules from the problem statement's Section 7 is its own small, stateless class
implementing `ValidationRule` (`backend/.../service/validation/rules/`). `ValidationEngineService`
loads the enabled rule set + configured severities from `validation_rule_config`, runs every rule
against a `ValidationContext` (the loan, the raw CSV row if this is an ingestion-time call, the
latest servicer-update row if one exists, and a snapshot of other loans for cross-record checks),
and persists a `ValidationResult` row for **every** rule — pass or fail.

Two rules (`MISSING_LOAN_ID`, `DUPLICATE_LOAN_ID`) are structurally guaranteed to pass by the time
they run against a persisted `Loan`, because rows failing those checks are rejected during
ingestion and never become a `Loan` row. They're still registered and evaluated so the
`validation_rule_config` catalog and the `validation_results` audit trail stay complete and
honest about what was checked, rather than silently assuming.

Rules are individually unit-testable with no Spring context (`ValidationRulesTest`), and the
`ValidationRule` interface makes adding a new rule a one-class, one-seed-row change.

## AI feature design

`AiProvider` is a two-method interface (`getModelName()`, `complete(String prompt)`).
`AiReviewService` builds task-specific prompts (`TASK: EXPLAIN`, `TASK: SUGGEST_CORRECTION`, etc.)
and is the only thing that knows about prompt structure — the provider itself just completes text.

Two providers ship:

- **`MockAiProvider`** (default, `AI_PROVIDER=mock`): parses simple markers out of its own
  prompts (rule code, field name, actual/expected values) and returns a templated-but-genuinely-
  prompt-specific response. Zero external dependency, so the demo always works.
- **`OllamaAiProvider`** (`AI_PROVIDER=ollama`): calls a local Ollama instance's
  `/api/generate` endpoint non-streaming.

**Control enforcement** (the "AI must never silently modify data" requirement): every AI call
persists an `ai_recommendations` row with `reviewer_decision = PENDING` *before* returning to the
caller. The suggested field/value is never written to a `loans` row anywhere in `AiReviewService`
except inside `decide()`, and only when the reviewer's decision is `ACCEPTED` or `EDITED` — a
`REJECTED` decision, or simply never calling `decide()`, leaves the loan untouched. This is
enforced structurally (there's exactly one code path that can write AI-influenced data to a loan),
not just by convention.

## Verified-record hashing

`VerifiedLoanService` builds a canonical `Map<String,Object>` of the loan's fixed field set,
serializes it via Jackson with `ORDER_MAP_ENTRIES_BY_KEYS` (so the same loan state always produces
byte-identical JSON regardless of map iteration order), and SHA-256-hashes that JSON string. The
hash is recomputed and the `verified_loans` row is upserted every time a loan is (re-)approved, so
the hash is a meaningful "has anything in the canonical record changed since verification"
signal — not a one-time snapshot that goes stale silently.

## Audit trail

`AuditService` is the single choke point every other service writes through (`log(eventType, ...)`
). This was a deliberate trade-off: a shared logging service instead of, say, JPA entity
listeners or Spring AOP around each repository, because explicit call sites make it obvious in
each service's code exactly what triggers an audit entry and with what description — at the cost
of needing to remember to call it (mitigated by keeping the call sites small and co-located with
the state change they describe).

## Trade-offs and things a production version would do differently

- **Synchronous CSV ingestion** — fine at hackathon scale (thousands of rows), would need to move
  to an async job with progress polling for real loan-tape sizes (hundreds of thousands of rows).
- **No caching layer** — `validation_rule_config` is read from the DB on every validation run;
  fine at this scale, would cache with a short TTL or a config-change event at larger scale.
- **JWT with no refresh-token flow** — a 24-hour token is issued at login with no rotation; a
  production system would add refresh tokens and shorter access-token lifetimes.
- **`current_status` on `loans` is a single mutable field**, not a full state machine with
  guarded transitions — acceptable for the linear workflow this demo exercises
  (`PENDING_VALIDATION → VALID/EXCEPTION → VERIFIED/REJECTED/CORRECTION_REQUESTED`), but a
  system with more complex workflows (e.g. re-opening a verified record) would want an explicit
  state machine with transition guards.
