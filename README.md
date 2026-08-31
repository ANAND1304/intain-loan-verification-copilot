# Loan Data Verification Copilot

Built for the **Intain Campus FinTech Challenge 2026 – Full Stack Track**. Turns a messy loan
tape into a validated, AI-assisted, auditable, hashed dataset.

## Architecture at a glance

```
React (Vite + Tailwind) ──HTTP/JWT──▶ Spring Boot 3 (Java 17) ──JDBC──▶ PostgreSQL 16
                                              │
                                              └──▶ AiProvider interface ──▶ Mock (default) or Ollama
```

- **Frontend**: React + React Router + Tailwind CSS v4, talks to the backend over a JSON REST API.
- **Backend**: Spring Boot 3 / Java 17, layered `controller → service → repository`, Flyway-managed
  schema, stateless JWT auth, role-based method security (`DATA_OPERATOR`, `REVIEWER`,
  `DATA_CONSUMER`).
- **Database**: PostgreSQL. See `docs/ARCHITECTURE.md` for the full schema and rationale.
- **AI**: a provider-agnostic `AiProvider` interface. Ships with a deterministic `MockAiProvider`
  (default, zero external dependencies, always works) and an `OllamaAiProvider` for a real local
  LLM. Every AI call is logged to `ai_recommendations` before a human ever sees it; nothing is
  written back to a loan record until a reviewer explicitly accepts or edits the suggestion.

Full design rationale: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md). API reference:
[`docs/API.md`](docs/API.md). How AI was used to build this: [`docs/AI_DEVELOPMENT_LOG.md`](docs/AI_DEVELOPMENT_LOG.md).

## ⚠️ Known limitation: this was built without a live build/run loop

This codebase was written by Claude inside a sandboxed chat environment with **no network access
to Maven Central** and **no local PostgreSQL/Docker daemon** (confirmed by directly running
`mvn compile`, which returned `403 Forbidden` from the sandbox's egress proxy). As a result:

- The **frontend** was genuinely built and verified in that sandbox (`npm run build` succeeds
  cleanly, zero errors/warnings).
- The **backend** was written and manually reviewed (package/import consistency, brace balance,
  duplicate-class checks — see `docs/AI_DEVELOPMENT_LOG.md`) but **has not been compiled**. Your
  first `mvn spring-boot:run` on your own machine is the first real compile. If it fails, please
  share the exact error — it will very likely be a small, fixable issue (a missing import, a typo
  in a method reference), not a structural problem.

## Prerequisites

- **Java 17+** and **Maven 3.8+** (for the backend)
- **Node.js 20+** and **npm** (for the frontend)
- **PostgreSQL 16** (or use Docker Compose, which provides it for you)
- *(Optional)* **Docker & Docker Compose**, for the one-command path
- *(Optional)* **[Ollama](https://ollama.com)**, if you want a real local LLM instead of the
  built-in deterministic mock AI provider

## Quick start with Docker Compose (recommended)

```bash
cp .env.example .env    # adjust if you want, defaults work out of the box
docker compose up --build
```

- Frontend: http://localhost:8081
- Backend API: http://localhost:8080/api
- Postgres: localhost:5432 (`loan_admin` / `loan_admin_dev_pw` by default)

Flyway creates the schema and seeds the 3 demo users automatically on first backend startup.

## Manual setup (without Docker)

### 1. Database

```bash
createdb loan_verification
# or, if your Postgres user needs a password prompt / different user:
# psql -U postgres -c "CREATE DATABASE loan_verification;"
```

### 2. Backend

```bash
cd backend
cp ../.env.example .env   # or just export the variables listed in application.yml
mvn spring-boot:run
```

Backend runs on `http://localhost:8080`. Flyway migrations run automatically on startup — you'll
see `V1__init_schema.sql` and `V2__seed_users_and_rules.sql` applied in the logs.

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend runs on `http://localhost:5173` and expects the backend at `http://localhost:8080/api`
(configurable via `VITE_API_BASE_URL` in `frontend/.env`, see `frontend/.env.example`).

## Environment variables

See [`.env.example`](.env.example) for the full list with defaults. Key ones:

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Postgres connection | `jdbc:postgresql://localhost:5432/loan_verification` |
| `JWT_SECRET` | HMAC signing key for JWTs | dev-only placeholder — **change for anything beyond a demo** |
| `AI_PROVIDER` | `mock` or `ollama` | `mock` |
| `OLLAMA_BASE_URL` / `OLLAMA_MODEL` | Only used when `AI_PROVIDER=ollama` | `http://localhost:11434` / `llama3.1` |
| `SEED_DEFAULT_PASSWORD` | Password Flyway seeds for the 3 demo users | `Password123!` |
| `VITE_API_BASE_URL` | Frontend → backend base URL | `http://localhost:8080/api` |

## Seed credentials

All three accounts share the same password: **`Password123!`**

| Email | Role |
|---|---|
| `operator@example.com` | Data Operator |
| `reviewer@example.com` | Reviewer |
| `consumer@example.com` | Data Consumer |

## Demo data

`database/demo-data/` contains:

- `loan_tape.csv` — 188 synthetic loans, deliberately seeded with every intentional data-quality
  issue described in the problem statement (missing/duplicate loan IDs, bad dates, negative
  balances, balance > principal, maturity before origination, bad payment status/DPD mismatch,
  missing document status, stale records, bad state codes, closed-with-balance, suspect duplicate
  borrowers, out-of-range interest rates).
- `servicer_update.csv` — a second-source file with balances/statuses that intentionally
  disagree with the loan tape for some loans (`CONFLICTING_SOURCE_VALUES`), and agree for others.
- `document_manifest.csv` — loan_id → document_status.
- `validation_rules.json`, `users.json` — reference copies of the rule catalog and seed users.
- `expected_exception_sample.csv` — a small map of `loan_id → expected_rule_code` for orientation.

## CSV format

`loan_tape.csv` / `servicer_update.csv` / `document_manifest.csv` are plain CSV with a header row.
`loan_tape.csv` column list (see Section 6 of the problem statement PDF):

```
loan_id, borrower_id, loan_type, origination_date, maturity_date, original_principal,
current_balance, interest_rate, term_months, borrower_state, loan_purpose, credit_grade,
employment_length, income_band, payment_status, days_past_due, servicer_name,
last_payment_date, last_updated_at, document_status, source_system
```

Dates accept `yyyy-MM-dd` (preferred), `MM/dd/yyyy`, `dd-MM-yyyy`, or `M/d/yyyy`. Anything else is
left blank on the loan record and flagged by the `INVALID_DATE_FORMAT` rule.

## API endpoints

Full reference with request/response shapes: [`docs/API.md`](docs/API.md). Summary:

```
POST /api/auth/login
GET  /api/auth/me

POST /api/uploads/loan-tape            (DATA_OPERATOR)
POST /api/uploads/servicer-update      (DATA_OPERATOR)
POST /api/uploads/document-manifest    (DATA_OPERATOR)
GET  /api/uploads/history

GET  /api/loans
GET  /api/loans/{loanId}

GET  /api/exceptions
GET  /api/exceptions/{id}
GET  /api/exceptions/{id}/history
POST /api/exceptions/{id}/comments           (REVIEWER)
PUT  /api/exceptions/{id}/fields             (REVIEWER)
POST /api/exceptions/{id}/approve            (REVIEWER)
POST /api/exceptions/{id}/reject             (REVIEWER)
POST /api/exceptions/{id}/request-correction (REVIEWER)

POST /api/ai/loans/{loanId}/explain              (REVIEWER)
POST /api/ai/loans/{loanId}/suggest-correction   (REVIEWER)
POST /api/ai/loans/{loanId}/compare-conflict     (REVIEWER)
POST /api/ai/loans/{loanId}/reviewer-notes       (REVIEWER)
POST /api/ai/loans/{loanId}/classify-severity    (REVIEWER)
GET  /api/ai/exceptions/summary                  (REVIEWER)
POST /api/ai/recommendations/{id}/decision       (REVIEWER)

GET  /api/verified-loans
GET  /api/verified-loans/{loanId}
POST /api/verified-loans/{loanId}/export

GET  /api/audit/{loanId}
GET  /api/audit/recent/all

GET  /api/summary
```

## 5-minute demo flow

1. Log in as `operator@example.com`.
2. **Upload CSV** → upload `database/demo-data/loan_tape.csv`. See the import/validation summary
   and the failed-row list.
3. Optionally upload `servicer_update.csv` and `document_manifest.csv` from the same page.
4. Open **Validation Summary**, filter to `EXCEPTION`, click into a failing loan.
5. Log out, log in as `reviewer@example.com`.
6. Open **Exception Queue**, click into the same loan.
7. In the **AI Review Panel**, click **Explain failure**, then **Suggest correction**.
8. **Accept** or **Reject** the AI recommendation.
9. **Approve** or **Reject** the loan from the reviewer actions panel. Approving creates the
   verified record automatically.
10. Log out, log in as `consumer@example.com`.
11. Open **Verified Records**, see the hashed, sealed record for the loan you just approved.
12. Open **Audit Trail**, filtered to that loan ID — see the full lineage from upload to
    verification.
13. Open the browser dev tools / a REST client and hit `GET /api/verified-loans/{loanId}` to show
    the raw API response.
14. Show `docs/AI_DEVELOPMENT_LOG.md`.

## Testing

```bash
cd backend
mvn test
```

- `ValidationRulesTest` — unit tests against individual validation rule classes (no Spring
  context needed).
- `AuthControllerIntegrationTest` — `@SpringBootTest` + MockMvc + H2, exercising login and
  JWT-protected endpoint rejection.

## Known limitations

- **Not compiled in this environment** — see the warning at the top of this file. Please report
  the first build error you hit and it will be fixed immediately.
- **Re-validation uses the persisted loan state, not the original raw row**, except at the moment
  of ingestion. This means `INVALID_DATE_FORMAT` / `INVALID_NUMERIC_VALUE` can only be detected
  right when a row is imported, not on a later "re-run validation" pass (no such endpoint exists
  yet — validation always runs as part of an upload).
- **`SUMMARIZE` AI recommendations are not persisted** to `ai_recommendations`, since that table's
  schema ties every recommendation to a single `loan_ref_id` and a batch summary isn't tied to one
  loan. The summary endpoint (`GET /api/ai/exceptions/summary`) calls the AI provider directly and
  returns the result without storing it.
- **`host.docker.internal`** (used for `OLLAMA_BASE_URL` in `docker-compose.yml` so the backend
  container can reach an Ollama instance running on your host) works out of the box on Docker
  Desktop (macOS/Windows). On Linux, add `extra_hosts: ["host.docker.internal:host-gateway"]` to
  the `backend` service in `docker-compose.yml`.
- **Field-edit and AI-accept "apply to loan" logic only supports a fixed allow-list of fields**
  (`payment_status`, `borrower_state`, `document_status`, `current_balance`, `credit_grade`,
  `days_past_due`) rather than arbitrary fields, to avoid accidentally exposing unsafe edits
  (e.g. `loan_id`) through the review UI.
- **No pagination on some list views** in the frontend beyond a fixed page size (25–50 rows) —
  fine for the ~200-row demo dataset, would need real pagination controls for a larger tape.
- Out of scope per the problem statement, and not implemented: real OCR, real blockchain, real
  underwriting/credit scoring, payment workflows, production-grade security hardening, a
  regulatory compliance engine.
