package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class NegativeBalanceRule implements ValidationRule {

    public static final String CODE = "NEGATIVE_BALANCE";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        BigDecimal balance = ctx.loan().getCurrentBalance();
        if (balance == null) {
            return ValidationOutcome.pass(CODE, "Current balance not present; skipped.");
        }
        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            return ValidationOutcome.fail(CODE, "current_balance", ">= 0", balance.toString(),
                    "Current balance is negative (" + balance + ").");
        }
        return ValidationOutcome.pass(CODE, "Current balance is non-negative.");
    }
}
