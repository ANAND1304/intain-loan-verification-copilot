package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class InvalidNumericValueRule implements ValidationRule {

    public static final String CODE = "INVALID_NUMERIC_VALUE";

    private static final List<String> NUMERIC_FIELDS =
            List.of("original_principal", "current_balance", "interest_rate", "term_months", "days_past_due");

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        Map<String, String> raw = ctx.currentRawRow();
        if (raw == null) {
            return ValidationOutcome.pass(CODE, "No raw row available to re-check numeric formats.");
        }

        for (String field : NUMERIC_FIELDS) {
            String rawValue = raw.get(field);
            boolean parsedIsNull = switch (field) {
                case "original_principal" -> ctx.loan().getOriginalPrincipal() == null;
                case "current_balance" -> ctx.loan().getCurrentBalance() == null;
                case "interest_rate" -> ctx.loan().getInterestRate() == null;
                case "term_months" -> ctx.loan().getTermMonths() == null;
                default -> ctx.loan().getDaysPastDue() == null;
            };
            if (rawValue != null && !rawValue.isBlank() && parsedIsNull) {
                return ValidationOutcome.fail(CODE, field, "numeric value", rawValue,
                        "Could not parse '" + field + "' value '" + rawValue + "' as a number.");
            }
        }
        return ValidationOutcome.pass(CODE, "All numeric fields parsed successfully.");
    }
}
