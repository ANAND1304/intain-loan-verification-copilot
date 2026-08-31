package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationConstants;
import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

@Component
public class StaleRecordRule implements ValidationRule {

    public static final String CODE = "STALE_RECORD";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        OffsetDateTime lastUpdated = ctx.loan().getLastUpdatedAt();
        if (lastUpdated == null) {
            return ValidationOutcome.pass(CODE, "last_updated_at not present; skipped.");
        }
        long daysSince = ChronoUnit.DAYS.between(lastUpdated, ctx.evaluationTime());
        if (daysSince > ValidationConstants.STALE_RECORD_THRESHOLD_DAYS) {
            return ValidationOutcome.fail(CODE, "last_updated_at",
                    "within " + ValidationConstants.STALE_RECORD_THRESHOLD_DAYS + " days", daysSince + " days ago",
                    "Record was last updated " + daysSince + " days ago, exceeding the "
                            + ValidationConstants.STALE_RECORD_THRESHOLD_DAYS + "-day freshness window.");
        }
        return ValidationOutcome.pass(CODE, "Record is within the freshness window.");
    }
}
