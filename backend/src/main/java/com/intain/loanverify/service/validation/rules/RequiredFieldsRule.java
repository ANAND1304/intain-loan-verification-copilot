package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RequiredFieldsRule implements ValidationRule {

    public static final String CODE = "REQUIRED_FIELDS_MISSING";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        Loan l = ctx.loan();
        List<String> missing = new ArrayList<>();
        if (isBlank(l.getBorrowerId())) missing.add("borrower_id");
        if (l.getOriginationDate() == null) missing.add("origination_date");
        if (l.getOriginalPrincipal() == null) missing.add("original_principal");
        if (l.getCurrentBalance() == null) missing.add("current_balance");
        if (isBlank(l.getBorrowerState())) missing.add("borrower_state");
        if (isBlank(l.getPaymentStatus())) missing.add("payment_status");

        if (missing.isEmpty()) {
            return ValidationOutcome.pass(CODE, "All required fields are present.");
        }
        return ValidationOutcome.fail(CODE, String.join(",", missing), "present", "missing",
                "Missing required field(s): " + String.join(", ", missing));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
