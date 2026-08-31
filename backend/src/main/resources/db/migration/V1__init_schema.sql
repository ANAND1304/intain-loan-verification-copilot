-- =========================================================================
-- Loan Data Verification Copilot - Core Schema
-- =========================================================================

-- ---------------------------------------------------------------------
-- users
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    role            VARCHAR(32)  NOT NULL CHECK (role IN ('DATA_OPERATOR', 'REVIEWER', 'DATA_CONSUMER')),
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- uploaded_files
-- ---------------------------------------------------------------------
CREATE TABLE uploaded_files (
    id                  BIGSERIAL PRIMARY KEY,
    file_name           VARCHAR(500) NOT NULL,
    file_type           VARCHAR(32)  NOT NULL CHECK (file_type IN ('LOAN_TAPE', 'SERVICER_UPDATE', 'DOCUMENT_MANIFEST')),
    uploaded_by         BIGINT       NOT NULL REFERENCES users(id),
    total_rows          INTEGER      NOT NULL DEFAULT 0,
    successful_rows     INTEGER      NOT NULL DEFAULT 0,
    failed_rows         INTEGER      NOT NULL DEFAULT 0,
    status              VARCHAR(32)  NOT NULL DEFAULT 'PROCESSING' CHECK (status IN ('PROCESSING', 'COMPLETED', 'FAILED')),
    checksum_sha256     VARCHAR(64),
    uploaded_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    completed_at        TIMESTAMPTZ
);

CREATE INDEX idx_uploaded_files_uploaded_by ON uploaded_files(uploaded_by);
CREATE INDEX idx_uploaded_files_uploaded_at ON uploaded_files(uploaded_at);

-- ---------------------------------------------------------------------
-- loans  (current normalized/canonical view of each loan)
-- ---------------------------------------------------------------------
CREATE TABLE loans (
    id                  BIGSERIAL PRIMARY KEY,
    loan_id             VARCHAR(100) NOT NULL UNIQUE,
    borrower_id         VARCHAR(100),
    loan_type           VARCHAR(100),
    origination_date    DATE,
    maturity_date       DATE,
    original_principal  NUMERIC(15,2),
    current_balance     NUMERIC(15,2),
    interest_rate       NUMERIC(6,3),
    term_months         INTEGER,
    borrower_state      VARCHAR(2),
    loan_purpose        VARCHAR(100),
    credit_grade        VARCHAR(10),
    employment_length   VARCHAR(50),
    income_band         VARCHAR(50),
    payment_status      VARCHAR(50),
    days_past_due       INTEGER,
    servicer_name       VARCHAR(150),
    last_payment_date   DATE,
    last_updated_at     TIMESTAMPTZ,
    document_status     VARCHAR(50),
    source_system       VARCHAR(100),
    current_status      VARCHAR(32) NOT NULL DEFAULT 'PENDING_VALIDATION'
                            CHECK (current_status IN ('PENDING_VALIDATION', 'VALID', 'EXCEPTION', 'CORRECTION_REQUESTED', 'VERIFIED', 'REJECTED')),
    latest_upload_id    BIGINT REFERENCES uploaded_files(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_loans_loan_id ON loans(loan_id);
CREATE INDEX idx_loans_borrower_id ON loans(borrower_id);
CREATE INDEX idx_loans_current_status ON loans(current_status);
CREATE INDEX idx_loans_borrower_state ON loans(borrower_state);

-- ---------------------------------------------------------------------
-- source_lineage  (every raw row ever imported, success or failure,
-- preserving exact source values and which file/row it came from)
-- ---------------------------------------------------------------------
CREATE TABLE source_lineage (
    id                  BIGSERIAL PRIMARY KEY,
    uploaded_file_id    BIGINT NOT NULL REFERENCES uploaded_files(id),
    loan_id             VARCHAR(100),
    loan_ref_id         BIGINT REFERENCES loans(id),
    source_row_number   INTEGER NOT NULL,
    raw_row_data        JSONB NOT NULL,
    import_status       VARCHAR(32) NOT NULL CHECK (import_status IN ('IMPORTED', 'FAILED')),
    failure_reason      TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_source_lineage_uploaded_file ON source_lineage(uploaded_file_id);
CREATE INDEX idx_source_lineage_loan_id ON source_lineage(loan_id);
CREATE INDEX idx_source_lineage_loan_ref ON source_lineage(loan_ref_id);

-- ---------------------------------------------------------------------
-- validation_rule_config  (makes the validation engine configurable
-- without a redeploy - toggle rules on/off, override default severity)
-- ---------------------------------------------------------------------
CREATE TABLE validation_rule_config (
    id                  BIGSERIAL PRIMARY KEY,
    rule_code           VARCHAR(100) NOT NULL UNIQUE,
    description         TEXT NOT NULL,
    default_severity    VARCHAR(16) NOT NULL CHECK (default_severity IN ('INFO', 'WARNING', 'CRITICAL')),
    enabled             BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- validation_results  (outcome of every rule run against every loan,
-- both pass and fail, for a full explainable trail)
-- ---------------------------------------------------------------------
CREATE TABLE validation_results (
    id                  BIGSERIAL PRIMARY KEY,
    loan_ref_id         BIGINT NOT NULL REFERENCES loans(id),
    uploaded_file_id    BIGINT REFERENCES uploaded_files(id),
    rule_code           VARCHAR(100) NOT NULL,
    severity            VARCHAR(16) NOT NULL CHECK (severity IN ('INFO', 'WARNING', 'CRITICAL')),
    passed              BOOLEAN NOT NULL,
    field_name          VARCHAR(100),
    expected_value       TEXT,
    actual_value        TEXT,
    message             TEXT NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_validation_results_loan_ref ON validation_results(loan_ref_id);
CREATE INDEX idx_validation_results_passed ON validation_results(passed);
CREATE INDEX idx_validation_results_rule_code ON validation_results(rule_code);

-- ---------------------------------------------------------------------
-- exceptions  (one open workflow item per failing loan; regenerated
-- validation failures roll into the same open exception)
-- ---------------------------------------------------------------------
CREATE TABLE exceptions (
    id                  BIGSERIAL PRIMARY KEY,
    loan_ref_id         BIGINT NOT NULL REFERENCES loans(id),
    exception_type      VARCHAR(100) NOT NULL,
    severity            VARCHAR(16) NOT NULL CHECK (severity IN ('INFO', 'WARNING', 'CRITICAL')),
    status              VARCHAR(32) NOT NULL DEFAULT 'OPEN'
                            CHECK (status IN ('OPEN', 'IN_REVIEW', 'APPROVED', 'REJECTED', 'CORRECTION_REQUESTED')),
    summary             TEXT NOT NULL,
    assigned_to         BIGINT REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at         TIMESTAMPTZ
);

CREATE INDEX idx_exceptions_loan_ref ON exceptions(loan_ref_id);
CREATE INDEX idx_exceptions_status ON exceptions(status);
CREATE INDEX idx_exceptions_severity ON exceptions(severity);
CREATE INDEX idx_exceptions_type ON exceptions(exception_type);

-- ---------------------------------------------------------------------
-- review_comments  (full reviewer action history: comments, edits,
-- approvals, rejections, correction requests)
-- ---------------------------------------------------------------------
CREATE TABLE review_comments (
    id                  BIGSERIAL PRIMARY KEY,
    exception_id        BIGINT NOT NULL REFERENCES exceptions(id),
    loan_ref_id         BIGINT NOT NULL REFERENCES loans(id),
    reviewer_id         BIGINT NOT NULL REFERENCES users(id),
    action_type         VARCHAR(32) NOT NULL
                            CHECK (action_type IN ('COMMENT', 'FIELD_EDIT', 'APPROVE', 'REJECT', 'REQUEST_CORRECTION')),
    comment_text        TEXT,
    field_name          VARCHAR(100),
    old_value           TEXT,
    new_value           TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_review_comments_exception ON review_comments(exception_id);
CREATE INDEX idx_review_comments_loan_ref ON review_comments(loan_ref_id);
CREATE INDEX idx_review_comments_reviewer ON review_comments(reviewer_id);

-- ---------------------------------------------------------------------
-- ai_recommendations  (every AI call is logged before a human ever
-- sees or acts on it; reviewer_decision tracks accept/reject/edit)
-- ---------------------------------------------------------------------
CREATE TABLE ai_recommendations (
    id                  BIGSERIAL PRIMARY KEY,
    loan_ref_id         BIGINT NOT NULL REFERENCES loans(id),
    exception_id        BIGINT REFERENCES exceptions(id),
    recommendation_type VARCHAR(32) NOT NULL
                            CHECK (recommendation_type IN
                                ('EXPLAIN', 'SUGGEST_CORRECTION', 'COMPARE_CONFLICT', 'REVIEWER_NOTES',
                                 'SEVERITY_CLASSIFICATION', 'SUMMARY')),
    model_name          VARCHAR(100) NOT NULL,
    prompt_text         TEXT NOT NULL,
    response_text       TEXT NOT NULL,
    suggested_field      VARCHAR(100),
    suggested_value      TEXT,
    confidence          NUMERIC(4,3),
    reviewer_decision   VARCHAR(16) NOT NULL DEFAULT 'PENDING'
                            CHECK (reviewer_decision IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EDITED')),
    reviewer_id         BIGINT REFERENCES users(id),
    decided_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_recommendations_loan_ref ON ai_recommendations(loan_ref_id);
CREATE INDEX idx_ai_recommendations_exception ON ai_recommendations(exception_id);
CREATE INDEX idx_ai_recommendations_decision ON ai_recommendations(reviewer_decision);

-- ---------------------------------------------------------------------
-- verified_loans  (final trusted, hashed, traceable record)
-- ---------------------------------------------------------------------
CREATE TABLE verified_loans (
    id                      BIGSERIAL PRIMARY KEY,
    loan_ref_id             BIGINT NOT NULL UNIQUE REFERENCES loans(id),
    canonical_data          JSONB NOT NULL,
    source_file_reference   BIGINT REFERENCES uploaded_files(id),
    validation_summary      JSONB NOT NULL,
    review_comment_id       BIGINT REFERENCES review_comments(id),
    ai_recommendation_id    BIGINT REFERENCES ai_recommendations(id),
    verified_by             BIGINT NOT NULL REFERENCES users(id),
    verified_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    record_hash             VARCHAR(64) NOT NULL,
    exported_at             TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_verified_loans_loan_ref ON verified_loans(loan_ref_id);
CREATE INDEX idx_verified_loans_verified_at ON verified_loans(verified_at);

-- ---------------------------------------------------------------------
-- audit_logs  (append-only trail of every meaningful event)
-- ---------------------------------------------------------------------
CREATE TABLE audit_logs (
    id                  BIGSERIAL PRIMARY KEY,
    event_type          VARCHAR(64) NOT NULL,
    loan_ref_id         BIGINT REFERENCES loans(id),
    entity_type         VARCHAR(64),
    entity_id           BIGINT,
    actor_id            BIGINT REFERENCES users(id),
    actor_role          VARCHAR(32),
    description         TEXT NOT NULL,
    metadata            JSONB,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_loan_ref ON audit_logs(loan_ref_id);
CREATE INDEX idx_audit_logs_event_type ON audit_logs(event_type);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);
