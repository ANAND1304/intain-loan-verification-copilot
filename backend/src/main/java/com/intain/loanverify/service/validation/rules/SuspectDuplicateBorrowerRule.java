package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Flags loans that share the same borrower_id + original_principal +
 * origination_date combination as another loan_id in the comparable set.
 * This is an INFO-severity heads-up (per the seeded rule catalog), not
 * necessarily an error - some borrowers legitimately take out more than one
 * loan on the same day - so it is surfaced for a reviewer's judgment rather
 * than auto-rejected.
 */
@Component
public class SuspectDuplicateBorrowerRule implements ValidationRule {

    public static final String CODE = "SUSPECT_DUPLICATE_BORROWER";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        Loan loan = ctx.loan();
        if (loan.getBorrowerId() == null || loan.getOriginalPrincipal() == null || loan.getOriginationDate() == null) {
            return ValidationOutcome.pass(CODE, "Borrower ID, principal, or origination date not present; skipped.");
        }

        List<Loan> matches = ctx.comparableLoans() == null ? List.of() : ctx.comparableLoans().stream()
                .filter(other -> !other.getLoanId().equals(loan.getLoanId()))
                .filter(other -> loan.getBorrowerId().equals(other.getBorrowerId()))
                .filter(other -> loan.getOriginalPrincipal().compareTo(
                        other.getOriginalPrincipal() == null ? java.math.BigDecimal.valueOf(-1) : other.getOriginalPrincipal()) == 0)
                .filter(other -> loan.getOriginationDate().equals(other.getOriginationDate()))
                .toList();

        if (!matches.isEmpty()) {
            String otherIds = matches.stream().map(Loan::getLoanId).reduce((a, b) -> a + ", " + b).orElse("");
            return ValidationOutcome.fail(CODE, "borrower_id/original_principal/origination_date",
                    "unique combination", otherIds,
                    "Borrower " + loan.getBorrowerId() + " has the same principal and origination date as loan(s): " + otherIds + ".");
        }
        return ValidationOutcome.pass(CODE, "No suspiciously duplicated borrower record found.");
    }
}
