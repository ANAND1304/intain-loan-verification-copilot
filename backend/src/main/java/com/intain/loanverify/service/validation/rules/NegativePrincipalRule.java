package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class NegativePrincipalRule implements ValidationRule {

    public static final String CODE = "NEGATIVE_PRINCIPAL";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        BigDecimal principal = ctx.loan().getOriginalPrincipal();
        if (principal == null) {
            return ValidationOutcome.pass(CODE, "Original principal not present; skipped.");
        }
        if (principal.compareTo(BigDecimal.ZERO) < 0) {
            return ValidationOutcome.fail(CODE, "original_principal", ">= 0", principal.toString(),
                    "Original principal is negative (" + principal + ").");
        }
        return ValidationOutcome.pass(CODE, "Original principal is non-negative.");
    }
}
