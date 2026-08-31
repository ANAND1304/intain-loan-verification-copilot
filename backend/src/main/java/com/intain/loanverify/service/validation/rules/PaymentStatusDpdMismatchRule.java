package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

@Component
public class PaymentStatusDpdMismatchRule implements ValidationRule {

    public static final String CODE = "PAYMENT_STATUS_DPD_MISMATCH";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        String status = ctx.loan().getPaymentStatus();
        Integer dpd = ctx.loan().getDaysPastDue();
        if (status == null || dpd == null) {
            return ValidationOutcome.pass(CODE, "Payment status or days-past-due not present; skipped.");
        }
        String upper = status.toUpperCase();

        if (upper.equals("CURRENT") && dpd > 0) {
            return ValidationOutcome.fail(CODE, "payment_status/days_past_due", "days_past_due = 0", dpd.toString(),
                    "Payment status is CURRENT but days_past_due is " + dpd + ".");
        }
        if ((upper.equals("DELINQUENT") || upper.equals("DEFAULT") || upper.equals("LATE")) && dpd == 0) {
            return ValidationOutcome.fail(CODE, "payment_status/days_past_due", "days_past_due > 0", "0",
                    "Payment status is " + upper + " but days_past_due is 0.");
        }
        return ValidationOutcome.pass(CODE, "Payment status is consistent with days past due.");
    }
}
