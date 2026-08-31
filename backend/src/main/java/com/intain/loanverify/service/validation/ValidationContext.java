package com.intain.loanverify.service.validation;

import com.intain.loanverify.entity.Loan;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Everything a rule might need beyond the Loan entity itself:
 * - the raw string values from the row currently being ingested (so date/numeric
 *   parse failures can report the original bad string, not just "null")
 * - the latest raw servicer-update row for this loan_id, if one exists
 * - a snapshot of other active loans, for cross-record checks (suspected duplicate
 *   borrowers, in-file duplicate loan IDs already filtered out earlier)
 */
public record ValidationContext(
        Loan loan,
        Map<String, String> currentRawRow,
        Map<String, String> latestServicerUpdateRow,
        List<Loan> comparableLoans,
        OffsetDateTime evaluationTime
) {}
