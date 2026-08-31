package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationConstants;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

@Component
public class InvalidPaymentStatusRule implements ValidationRule {

    public static final String CODE = "INVALID_PAYMENT_STATUS";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        String status = ctx.loan().getPaymentStatus();
        if (status == null || status.isBlank()) {
            return ValidationOutcome.pass(CODE, "Payment status not present; handled by required-fields rule.");
        }
        if (!ValidationConstants.VALID_PAYMENT_STATUSES.contains(status.toUpperCase())) {
            return ValidationOutcome.fail(CODE, "payment_status",
                    String.join("|", ValidationConstants.VALID_PAYMENT_STATUSES), status,
                    "Payment status '" + status + "' is not a recognized value.");
        }
        return ValidationOutcome.pass(CODE, "Payment status is a recognized value.");
    }
}
