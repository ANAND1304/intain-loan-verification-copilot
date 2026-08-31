package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class MaturityBeforeOriginationRule implements ValidationRule {

    public static final String CODE = "MATURITY_BEFORE_ORIGINATION";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        LocalDate origination = ctx.loan().getOriginationDate();
        LocalDate maturity = ctx.loan().getMaturityDate();
        if (origination == null || maturity == null) {
            return ValidationOutcome.pass(CODE, "Origination or maturity date not present; skipped.");
        }
        if (maturity.isBefore(origination)) {
            return ValidationOutcome.fail(CODE, "maturity_date", ">= " + origination, maturity.toString(),
                    "Maturity date (" + maturity + ") is before origination date (" + origination + ").");
        }
        return ValidationOutcome.pass(CODE, "Maturity date is on or after origination date.");
    }
}
