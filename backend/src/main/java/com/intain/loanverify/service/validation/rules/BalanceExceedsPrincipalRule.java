package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class BalanceExceedsPrincipalRule implements ValidationRule {

    public static final String CODE = "BALANCE_EXCEEDS_PRINCIPAL";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        BigDecimal balance = ctx.loan().getCurrentBalance();
        BigDecimal principal = ctx.loan().getOriginalPrincipal();
        if (balance == null || principal == null) {
            return ValidationOutcome.pass(CODE, "Balance or principal not present; skipped.");
        }
        if (balance.compareTo(principal) > 0) {
            return ValidationOutcome.fail(CODE, "current_balance", "<= " + principal, balance.toString(),
                    "Current balance (" + balance + ") exceeds original principal (" + principal + ").");
        }
        return ValidationOutcome.pass(CODE, "Current balance does not exceed original principal.");
    }
}
