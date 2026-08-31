package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

/**
 * Rows with a missing loan_id are rejected at ingestion time and never become
 * a Loan row (see CsvIngestionService), so by the time this rule runs against
 * a persisted Loan it always passes. Kept as an explicit rule so the audit
 * trail/validation_rule_config catalog stays complete and the check is
 * documented rather than silently assumed.
 */
@Component
public class MissingLoanIdRule implements ValidationRule {

    public static final String CODE = "MISSING_LOAN_ID";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        String loanId = ctx.loan().getLoanId();
        if (loanId == null || loanId.isBlank()) {
            return ValidationOutcome.fail(CODE, "loan_id", "present", "missing", "Loan ID is missing.");
        }
        return ValidationOutcome.pass(CODE, "Loan ID is present.");
    }
}
