# API Reference

Base URL: `http://localhost:8080/api` (configurable via `VITE_API_BASE_URL` on the frontend, or
just call it directly).

All endpoints except `/auth/login` require an `Authorization: Bearer <token>` header. Role
requirements are noted per endpoint; unlisted roles receive `403 Forbidden`.

Error responses share one shape:

```json
{
  "timestamp": "2026-08-31T10:15:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "No loan found with loan_id LN100042",
  "path": "/api/loans/LN100042",
  "fieldErrors": null
}
```

---

## Auth

### `POST /api/auth/login`
No auth required.

**Request**
```json
{ "email": "reviewer@example.com", "password": "Password123!" }
```

**Response `200`**
```json
{
  "token": "eyJhbGciOi...",
  "tokenType": "Bearer",
  "user": { "id": 2, "email": "reviewer@example.com", "fullName": "Raj Reviewer", "role": "REVIEWER" }
}
```

### `GET /api/auth/me`
Any authenticated user. Returns the same `user` shape as above.

---

## Uploads (`DATA_OPERATOR` for POSTs; any role for history)

### `POST /api/uploads/loan-tape` · `POST /api/uploads/servicer-update` · `POST /api/uploads/document-manifest`
`multipart/form-data`, field name `file`.

**Response `200`**
```json
{
  "uploadedFileId": 4,
  "fileName": "loan_tape.csv",
  "fileType": "LOAN_TAPE",
  "totalRows": 188,
  "successfulRows": 181,
  "failedRows": 7,
  "status": "COMPLETED",
  "uploadedAt": "2026-08-31T10:00:00Z",
  "failedRowSamples": [
    { "rowNumber": 12, "loanId": null, "reason": "MISSING_LOAN_ID: loan_id is blank", "rawData": "{...}" }
  ]
}
```

### `GET /api/uploads/history`
Returns an array of upload summaries, most recent first.

---

## Loans (any authenticated role)

### `GET /api/loans?loanId=&borrowerId=&status=&page=0&size=25`
`status` is one of `PENDING_VALIDATION | VALID | EXCEPTION | CORRECTION_REQUESTED | VERIFIED | REJECTED`.
Returns a Spring `Page<LoanDto>` (`content`, `totalElements`, `totalPages`, ...).

### `GET /api/loans/{loanId}`
`{loanId}` is the **business** loan ID (e.g. `LN100042`), not the numeric DB id.

**Response `200`**
```json
{
  "loan": { "...": "all normalized loan fields + currentStatus" },
  "validationResults": [ { "ruleCode": "...", "severity": "...", "passed": false, "message": "..." } ],
  "reviewHistory": [ { "actionType": "APPROVE", "reviewerEmail": "...", "createdAt": "..." } ],
  "aiRecommendations": [ { "recommendationType": "EXPLAIN", "responseText": "...", "reviewerDecision": "PENDING" } ],
  "openExceptionId": 17
}
```

---

## Exception queue (`REVIEWER` for actions; broader read access)

### `GET /api/exceptions?status=&severity=&exceptionType=&search=&page=0&size=25`
### `GET /api/exceptions/{id}`
### `GET /api/exceptions/{id}/history`

### `POST /api/exceptions/{id}/comments` — REVIEWER
```json
{ "commentText": "Confirmed with servicer, balance is correct." }
```

### `PUT /api/exceptions/{id}/fields` — REVIEWER
```json
{ "fieldName": "payment_status", "newValue": "CURRENT", "comment": "Corrected after servicer call." }
```
`fieldName` must be one of: `payment_status`, `borrower_state`, `document_status`,
`current_balance`, `days_past_due`, `credit_grade`.

### `POST /api/exceptions/{id}/approve` · `/reject` · `/request-correction` — REVIEWER
```json
{ "comment": "Optional comment" }
```
Approving an exception re-validates is not required — it directly sets the loan to `VALID` and
creates/updates the corresponding `verified_loans` row (hash included).

---

## AI review (`REVIEWER`)

### `POST /api/ai/loans/{loanId}/explain?exceptionId=`
### `POST /api/ai/loans/{loanId}/suggest-correction?exceptionId=`
### `POST /api/ai/loans/{loanId}/compare-conflict?exceptionId=`
### `POST /api/ai/loans/{loanId}/reviewer-notes?exceptionId=`
### `POST /api/ai/loans/{loanId}/classify-severity?exceptionId=`

All return an `AiRecommendationDto`:
```json
{
  "id": 9,
  "loanId": "LN100042",
  "exceptionId": 17,
  "recommendationType": "EXPLAIN",
  "modelName": "mock-rule-based-v1",
  "promptText": "TASK: EXPLAIN\n...",
  "responseText": "This exception was raised by rule ...",
  "suggestedField": null,
  "suggestedValue": null,
  "confidence": null,
  "reviewerDecision": "PENDING",
  "reviewerEmail": null,
  "decidedAt": null,
  "createdAt": "2026-08-31T10:05:00Z"
}
```

### `GET /api/ai/exceptions/summary`
Batch-level, not persisted (see README known limitations). Returns `{ "summary": "..." }`.

### `POST /api/ai/recommendations/{id}/decision`
```json
{ "decision": "ACCEPTED", "editedValue": null, "reviewerComment": "Looks right." }
```
`decision` is one of `ACCEPTED | REJECTED | EDITED`. When `EDITED`, `editedValue` is applied to
`suggestedField` on the loan instead of the AI's original `suggestedValue`.

---

## Verified loans (any authenticated role)

### `GET /api/verified-loans?search=&page=0&size=25`
### `GET /api/verified-loans/{loanId}`
```json
{
  "id": 5,
  "loanId": "LN100042",
  "canonicalData": "{\"borrowerId\":\"BR20042\",...}",
  "sourceFileName": "loan_tape.csv",
  "validationSummary": "{\"totalRulesRun\":18,\"failureCount\":0,...}",
  "verifiedByEmail": "reviewer@example.com",
  "verifiedAt": "2026-08-31T10:10:00Z",
  "recordHash": "3f9a2c...e71b",
  "exportedAt": null
}
```

### `POST /api/verified-loans/{loanId}/export`
Marks `exportedAt`, logs a `VERIFIED_RECORD_EXPORTED` audit event, returns the updated record.

---

## Audit (any authenticated role)

### `GET /api/audit/{loanId}`
Full chronological event list for one loan.

### `GET /api/audit/recent/all`
Most recent 200 events across all loans.

---

## Summary (any authenticated role)

### `GET /api/summary`
```json
{
  "totalLoans": 188,
  "validLoans": 140,
  "exceptionLoans": 41,
  "verifiedLoans": 12,
  "rejectedLoans": 3,
  "openExceptions": 35,
  "criticalExceptions": 18,
  "dataQualityScorePercent": 80.85,
  "exceptionsBySeverity": { "INFO": 2, "WARNING": 20, "CRITICAL": 18 },
  "exceptionsByType": { "VALIDATION_FAILURE": 41 }
}
```
