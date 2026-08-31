-- =========================================================================
-- Seed demo users (dev-only password, see README.md).
-- Password for all three accounts: Password123!
-- Hash below is BCrypt (10 rounds) of that literal string.
-- =========================================================================
INSERT INTO users (email, password_hash, full_name, role) VALUES
    ('operator@example.com', '$2b$10$cd26711Pe.UuU1XUcv6FJeTmQ5OFpL7eDFnTCoPItE3j2CxNQW.qC', 'Olivia Operator', 'DATA_OPERATOR'),
    ('reviewer@example.com', '$2b$10$cd26711Pe.UuU1XUcv6FJeTmQ5OFpL7eDFnTCoPItE3j2CxNQW.qC', 'Raj Reviewer',    'REVIEWER'),
    ('consumer@example.com', '$2b$10$cd26711Pe.UuU1XUcv6FJeTmQ5OFpL7eDFnTCoPItE3j2CxNQW.qC', 'Casey Consumer',  'DATA_CONSUMER');

-- =========================================================================
-- Seed the configurable validation rule catalog.
-- The engine reads these at runtime; toggling `enabled` or changing
-- `default_severity` here changes behavior without a code deploy.
-- =========================================================================
INSERT INTO validation_rule_config (rule_code, description, default_severity, enabled) VALUES
    ('REQUIRED_FIELDS_MISSING',      'Required field(s) missing from the loan record',                              'CRITICAL', TRUE),
    ('MISSING_LOAN_ID',              'Loan ID is missing or blank',                                                  'CRITICAL', TRUE),
    ('DUPLICATE_LOAN_ID',            'Loan ID appears more than once across imports',                                'CRITICAL', TRUE),
    ('INVALID_DATE_FORMAT',          'A date field could not be parsed',                                             'CRITICAL', TRUE),
    ('INVALID_NUMERIC_VALUE',        'A numeric field is not a valid number',                                        'CRITICAL', TRUE),
    ('NEGATIVE_PRINCIPAL',           'Original principal is negative',                                               'CRITICAL', TRUE),
    ('NEGATIVE_BALANCE',             'Current balance is negative',                                                  'CRITICAL', TRUE),
    ('BALANCE_EXCEEDS_PRINCIPAL',    'Current balance is greater than original principal',                          'CRITICAL', TRUE),
    ('MATURITY_BEFORE_ORIGINATION',  'Maturity date is before the origination date',                                 'CRITICAL', TRUE),
    ('INVALID_PAYMENT_STATUS',       'Payment status is not one of the recognized values',                          'WARNING',  TRUE),
    ('PAYMENT_STATUS_DPD_MISMATCH',  'Payment status is inconsistent with days past due',                            'WARNING',  TRUE),
    ('MISSING_DOCUMENT_STATUS',      'Document status is missing for the loan',                                     'WARNING',  TRUE),
    ('STALE_RECORD',                 'Record has not been updated within the freshness window',                     'WARNING',  TRUE),
    ('CONFLICTING_SOURCE_VALUES',    'Loan tape and servicer update disagree on one or more fields',                'WARNING',  TRUE),
    ('INVALID_STATE_CODE',           'Borrower state is not a valid two-letter US state/territory code',            'WARNING',  TRUE),
    ('CLOSED_WITH_POSITIVE_BALANCE', 'Loan is marked closed/paid off but still shows a positive balance',           'CRITICAL', TRUE),
    ('SUSPECT_DUPLICATE_BORROWER',   'Borrower + loan amount + origination date combination looks duplicated',      'INFO',     TRUE),
    ('INTEREST_RATE_OUT_OF_RANGE',   'Interest rate falls outside the expected sane range',                        'WARNING',  TRUE);
