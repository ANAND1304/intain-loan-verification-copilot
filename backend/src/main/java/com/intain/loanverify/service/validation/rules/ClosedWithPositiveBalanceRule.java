package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationConstants;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ClosedWithPositiveBalanceRule implements ValidationRule {

    public static final String CODE = "CLOSED_WITH_POSITIVE_BALANCE";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        String status = ctx.loan().getPaymentStatus();
        BigDecimal balance = ctx.loan().getCurrentBalance();
        if (status == null || balance == null) {
            return ValidationOutcome.pass(CODE, "Payment status or balance not present; skipped.");
        }
        if (ValidationConstants.CLOSED_STATUSES.contains(status.toUpperCase())
                && balance.compareTo(BigDecimal.ZERO) > 0) {
            return ValidationOutcome.fail(CODE, "current_balance", "0", balance.toString(),
                    "Loan is marked " + status + " but still shows a positive balance of " + balance + ".");
        }
        return ValidationOutcome.pass(CODE, "Closed-status loans do not show a positive balance.");
    }
}
