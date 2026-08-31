package com.intain.loanverify.service.validation.rules;

import com.intain.loanverify.service.validation.ValidationContext;
import com.intain.loanverify.service.validation.ValidationOutcome;
import com.intain.loanverify.service.validation.ValidationRule;
import org.springframework.stereotype.Component;

@Component
public class MissingDocumentStatusRule implements ValidationRule {

    public static final String CODE = "MISSING_DOCUMENT_STATUS";

    @Override
    public String getCode() {
        return CODE;
    }

    @Override
    public ValidationOutcome evaluate(ValidationContext ctx) {
        String docStatus = ctx.loan().getDocumentStatus();
        if (docStatus == null || docStatus.isBlank()) {
            return ValidationOutcome.fail(CODE, "document_status", "present", "missing",
                    "Document status is missing for this loan.");
        }
        return ValidationOutcome.pass(CODE, "Document status is present.");
    }
}
