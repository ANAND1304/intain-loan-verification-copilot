package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationConstants;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class InterestRateOutOfRangeRule implements ValidationRule {

    public static final String CODE = "INTEREST_RATE_OUT_OF_RANGE";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        BigDecimal rate = ctx.loan().getInterestRate();
        if (rate == null) {
            return ValidationOutcome.pass(CODE, "Interest rate not present; skipped.");
        }
        double value = rate.doubleValue();
        if (value < ValidationConstants.MIN_SANE_INTEREST_RATE || value > ValidationConstants.MAX_SANE_INTEREST_RATE) {
            return ValidationOutcome.fail(CODE, "interest_rate",
                    ValidationConstants.MIN_SANE_INTEREST_RATE + "-" + ValidationConstants.MAX_SANE_INTEREST_RATE,
                    rate.toString(),
                    "Interest rate " + rate + "% is outside the expected "
                            + ValidationConstants.MIN_SANE_INTEREST_RATE + "-" + ValidationConstants.MAX_SANE_INTEREST_RATE + "% range.");
        }
        return ValidationOutcome.pass(CODE, "Interest rate is within the expected range.");
    }
}
