package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Compares the canonical loans.current_balance / payment_status against the
 * most recent servicer_update.csv row for the same loan_id (the raw update is
 * never applied directly to the canonical record - see CsvIngestionService -
 * so this rule is what actually surfaces the disagreement to a reviewer).
 */
@Component
public class ConflictingSourceValuesRule implements ValidationRule {

    public static final String CODE = "CONFLICTING_SOURCE_VALUES";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        Map<String, String> update = ctx.latestServicerUpdateRow();
        if (update == null || update.isEmpty()) {
            return ValidationOutcome.pass(CODE, "No servicer update available for comparison; skipped.");
        }

        Loan loan = ctx.loan();
        Map<String, String> conflicts = new LinkedHashMap<>();

        String updateBalance = update.get("current_balance");
        if (updateBalance != null && !updateBalance.isBlank() && loan.getCurrentBalance() != null) {
            try {
                BigDecimal updated = new BigDecimal(updateBalance.trim());
                if (updated.compareTo(loan.getCurrentBalance()) != 0) {
                    conflicts.put("current_balance", loan.getCurrentBalance() + " vs " + updated);
                }
            } catch (NumberFormatException ignored) {
                // Malformed servicer value: caught by other rules when that file's own row is validated.
            }
        }

        String updateStatus = update.get("payment_status");
        if (updateStatus != null && !updateStatus.isBlank() && loan.getPaymentStatus() != null
                && !updateStatus.trim().equalsIgnoreCase(loan.getPaymentStatus().trim())) {
            conflicts.put("payment_status", loan.getPaymentStatus() + " vs " + updateStatus.trim());
        }

        if (conflicts.isEmpty()) {
            return ValidationOutcome.pass(CODE, "Loan tape and servicer update agree on compared fields.");
        }

        String fields = String.join(", ", conflicts.keySet());
        String detail = conflicts.entrySet().stream()
                .map(e -> e.getKey() + " (" + e.getValue() + ")")
                .reduce((a, b) -> a + "; " + b).orElse("");
        return ValidationOutcome.fail(CODE, fields, "matching values across sources", detail,
                "Loan tape and servicer update disagree on: " + detail);
    }
}
