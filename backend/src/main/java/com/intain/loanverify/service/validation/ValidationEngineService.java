package com.intain.loanverify.service.validation;

import com.intain.loanverify.entity.*;
import com.intain.loanverify.entity.enums.ExceptionStatus;
import com.intain.loanverify.entity.enums.LoanStatus;
import com.intain.loanverify.entity.enums.Severity;
import com.intain.loanverify.repository.ExceptionRepository;
import com.intain.loanverify.repository.ValidationResultRepository;
import com.intain.loanverify.repository.ValidationRuleConfigRepository;
import com.intain.loanverify.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Orchestrates the configurable rule chain: loads enabled rules + their
 * configured severity from validation_rule_config, runs every rule against
 * the loan (recording BOTH passes and failures for a full explainable
 * trail), then rolls the outcome up into the loan's status and, if there are
 * failures, an open exception.
 */
@Service
@RequiredArgsConstructor
public class ValidationEngineService {

    private final List<ValidationRule> rules;
    private final ValidationRuleConfigRepository ruleConfigRepository;
    private final ValidationResultRepository validationResultRepository;
    private final ExceptionRepository exceptionRepository;
    private final AuditService auditService;

    @Transactional
    public List<ValidationResult> validateAndPersist(Loan loan, UploadedFile uploadedFile,
                                                       Map<String, String> currentRawRow,
                                                       Map<String, String> latestServicerUpdateRow,
                                                       List<Loan> comparableLoans) {

        Map<String, ValidationRuleConfig> configByCode = ruleConfigRepository.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(ValidationRuleConfig::getRuleCode, c -> c));

        ValidationContext ctx = new ValidationContext(loan, currentRawRow, latestServicerUpdateRow,
                comparableLoans, OffsetDateTime.now());

        List<ValidationResult> persisted = new java.util.ArrayList<>();
        Severity worstFailureSeverity = null;
        int failureCount = 0;
        StringBuilder failureSummary = new StringBuilder();

        for (ValidationRule rule : rules) {
            ValidationRuleConfig config = configByCode.get(rule.getCode());
            if (config != null && !Boolean.TRUE.equals(config.getEnabled())) {
                continue; // rule disabled via validation_rule_config
            }
            Severity severity = config != null ? config.getDefaultSeverity() : Severity.WARNING;

            ValidationOutcome outcome = rule.evaluate(ctx);

            ValidationResult result = ValidationResult.builder()
                    .loanRef(loan)
                    .uploadedFile(uploadedFile)
                    .ruleCode(outcome.ruleCode())
                    .severity(severity)
                    .passed(outcome.passed())
                    .fieldName(outcome.fieldName())
                    .expectedValue(outcome.expectedValue())
                    .actualValue(outcome.actualValue())
                    .message(outcome.message())
                    .build();
            persisted.add(validationResultRepository.save(result));

            if (!outcome.passed()) {
                failureCount++;
                if (failureSummary.length() > 0) failureSummary.append(" | ");
                failureSummary.append(outcome.ruleCode()).append(": ").append(outcome.message());
                if (worstFailureSeverity == null || severity.ordinal() > worstFailureSeverity.ordinal()) {
                    worstFailureSeverity = severity;
                }
            }
        }

        auditService.log("VALIDATION_EXECUTED", loan, "Loan", loan.getId(), null, null,
                "Validation engine ran " + persisted.size() + " rule(s); " + failureCount + " failure(s).",
                Map.of("failureCount", failureCount));

        if (failureCount == 0) {
            loan.setCurrentStatus(loan.getCurrentStatus() == LoanStatus.VERIFIED
                    ? LoanStatus.VERIFIED : LoanStatus.VALID);
        } else {
            loan.setCurrentStatus(LoanStatus.EXCEPTION);
            upsertException(loan, worstFailureSeverity, failureCount, failureSummary.toString());
        }

        return persisted;
    }

    private void upsertException(Loan loan, Severity severity, int failureCount, String summary) {
        Optional<ExceptionRecord> existing = exceptionRepository.findByLoanRefIdAndStatusIn(
                loan.getId(), List.of(ExceptionStatus.OPEN, ExceptionStatus.IN_REVIEW));

        ExceptionRecord exception = existing.orElseGet(() -> ExceptionRecord.builder()
                .loanRef(loan)
                .exceptionType("VALIDATION_FAILURE")
                .status(ExceptionStatus.OPEN)
                .build());

        exception.setSeverity(severity);
        exception.setSummary(failureCount + " validation failure(s): " + truncate(summary, 2000));
        ExceptionRecord saved = exceptionRepository.save(exception);

        auditService.log("EXCEPTION_CREATED", loan, "Exception", saved.getId(), null, null,
                "Exception " + (existing.isPresent() ? "updated" : "created") + " for loan " + loan.getLoanId()
                        + " with severity " + severity + ".", null);
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
