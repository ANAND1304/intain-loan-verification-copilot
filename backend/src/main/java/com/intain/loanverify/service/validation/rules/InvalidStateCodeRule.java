package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationConstants;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

@Component
public class InvalidStateCodeRule implements ValidationRule {

    public static final String CODE = "INVALID_STATE_CODE";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        String state = ctx.loan().getBorrowerState();
        if (state == null || state.isBlank()) {
            return ValidationOutcome.pass(CODE, "Borrower state not present; handled by required-fields rule.");
        }
        if (!ValidationConstants.VALID_STATE_CODES.contains(state.toUpperCase())) {
            return ValidationOutcome.fail(CODE, "borrower_state", "valid 2-letter US state/territory code", state,
                    "Borrower state '" + state + "' is not a recognized state/territory code.");
        }
        return ValidationOutcome.pass(CODE, "Borrower state is a recognized code.");
    }
}
