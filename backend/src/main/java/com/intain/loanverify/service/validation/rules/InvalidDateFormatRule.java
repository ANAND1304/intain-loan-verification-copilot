package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The ingestion layer already attempts to parse origination_date, maturity_date
 * and last_payment_date, leaving the Loan field null when parsing fails. This
 * rule turns those nulls-with-a-nonblank-raw-string into an explicit,
 * explainable CRITICAL failure that names the bad raw value.
 */
@Component
public class InvalidDateFormatRule implements ValidationRule {

    public static final String CODE = "INVALID_DATE_FORMAT";

    private static final List<String> DATE_FIELDS = List.of("origination_date", "maturity_date", "last_payment_date");

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        Map<String, String> raw = ctx.currentRawRow();
        if (raw == null) {
            return ValidationOutcome.pass(CODE, "No raw row available to re-check date formats.");
        }

        for (String field : DATE_FIELDS) {
            String rawValue = raw.get(field);
            boolean parsedIsNull = switch (field) {
                case "origination_date" -> ctx.loan().getOriginationDate() == null;
                case "maturity_date" -> ctx.loan().getMaturityDate() == null;
                default -> ctx.loan().getLastPaymentDate() == null;
            };
            if (rawValue != null && !rawValue.isBlank() && parsedIsNull) {
                return ValidationOutcome.fail(CODE, field, "ISO-8601 date (yyyy-MM-dd)", rawValue,
                        "Could not parse '" + field + "' value '" + rawValue + "' as a date.");
            }
        }
        return ValidationOutcome.pass(CODE, "All date fields parsed successfully.");
    }
}
