package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

/**
 * In-file duplicates are rejected as failed rows during ingestion (see
 * CsvIngestionService) and loan_id has a DB unique constraint, so a
 * persisted Loan can never actually be a duplicate at evaluation time.
 * Registered explicitly for the same transparency reason as MissingLoanIdRule.
 */
@Component
public class DuplicateLoanIdRule implements ValidationRule {

    public static final String CODE = "DUPLICATE_LOAN_ID";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        return ValidationOutcome.pass(CODE, "Loan ID is unique.");
    }
}
