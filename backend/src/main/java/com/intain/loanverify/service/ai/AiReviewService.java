package com.intain.loanverify.service.ai;

import com.intain.loanverify.dto.ai.AiRecommendationDto;
import com.intain.loanverify.entity.*;
import com.intain.loanverify.entity.enums.AiRecommendationType;
import com.intain.loanverify.entity.enums.AiReviewerDecision;
import com.intain.loanverify.exception.BadRequestException;
import com.intain.loanverify.exception.ResourceNotFoundException;
import com.intain.loanverify.repository.*;
import com.intain.loanverify.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every AI call here is logged to ai_recommendations BEFORE the reviewer
 * acts on it (see the *_and_persist naming). The suggested value is never
 * written to the loan until decide() is called with ACCEPTED or EDITED -
 * that is the "AI must never silently modify data" control from the spec,
 * enforced structurally rather than by convention.
 */
@Service
@RequiredArgsConstructor
public class AiReviewService {

    private final AiProvider aiProvider;
    private final LoanRepository loanRepository;
    private final ExceptionRepository exceptionRepository;
    private final ValidationResultRepository validationResultRepository;
    private final AiRecommendationRepository aiRecommendationRepository;
    private final AuditService auditService;

    @Transactional
    public AiRecommendationDto explain(String loanId, Long exceptionId, User requester) {
        Loan loan = getLoan(loanId);
        ExceptionRecord exception = exceptionId != null ? getException(exceptionId) : null;
        ValidationResult worstFailure = latestFailure(loan.getId());

        String prompt = "TASK: EXPLAIN\n" +
                "LOAN_ID: " + loan.getLoanId() + "\n" +
                "RULE_CODE: " + (worstFailure != null ? worstFailure.getRuleCode() : "UNKNOWN") + "\n" +
                "SEVERITY: " + (worstFailure != null ? worstFailure.getSeverity() : "UNKNOWN") + "\n" +
                "MESSAGE: " + (worstFailure != null ? worstFailure.getMessage() : "No failing rule found.") + "\n" +
                "Explain in plain language why this loan record failed validation.";

        return callAndPersist(loan, exception, AiRecommendationType.EXPLAIN, prompt, null, null, requester);
    }

    @Transactional
    public AiRecommendationDto suggestCorrection(String loanId, Long exceptionId, User requester) {
        Loan loan = getLoan(loanId);
        ExceptionRecord exception = exceptionId != null ? getException(exceptionId) : null;
        ValidationResult worstFailure = latestFailure(loan.getId());

        String field = worstFailure != null ? worstFailure.getFieldName() : null;
        String prompt = "TASK: SUGGEST_CORRECTION\n" +
                "LOAN_ID: " + loan.getLoanId() + "\n" +
                "FIELD: " + field + "\n" +
                "ACTUAL: " + (worstFailure != null ? worstFailure.getActualValue() : null) + "\n" +
                "EXPECTED: " + (worstFailure != null ? worstFailure.getExpectedValue() : null) + "\n" +
                "Suggest what the corrected value for this field should likely be, and why.";

        // The mock/LLM proposes reasoning in prose; it is NOT trusted to auto-pick a numeric
        // replacement value, so suggestedValue is intentionally left null here - a reviewer must
        // supply the actual replacement via the field-edit endpoint after reading the explanation.
        return callAndPersist(loan, exception, AiRecommendationType.SUGGEST_CORRECTION, prompt, field, null, requester);
    }

    @Transactional
    public AiRecommendationDto compareConflict(String loanId, Long exceptionId, User requester) {
        Loan loan = getLoan(loanId);
        ExceptionRecord exception = exceptionId != null ? getException(exceptionId) : null;
        ValidationResult conflict = validationResultRepository.findByLoanRefIdOrderByCreatedAtDesc(loan.getId())
                .stream().filter(r -> "CONFLICTING_SOURCE_VALUES".equals(r.getRuleCode()) && !r.getPassed())
                .findFirst().orElse(null);

        String prompt = "TASK: COMPARE_CONFLICT\n" +
                "LOAN_ID: " + loan.getLoanId() + "\n" +
                "CONFLICT_FIELD: " + (conflict != null ? conflict.getFieldName() : "unknown") + "\n" +
                "TAPE_VALUE: " + (conflict != null ? extractTapeSide(conflict.getActualValue()) : "unknown") + "\n" +
                "UPDATE_VALUE: " + (conflict != null ? extractUpdateSide(conflict.getActualValue()) : "unknown") + "\n" +
                "Compare the two values and recommend which is more likely to be reliable.";

        return callAndPersist(loan, exception, AiRecommendationType.COMPARE_CONFLICT, prompt,
                conflict != null ? conflict.getFieldName() : null, null, requester);
    }

    @Transactional
    public AiRecommendationDto generateReviewerNotes(String loanId, Long exceptionId, User requester) {
        Loan loan = getLoan(loanId);
        ExceptionRecord exception = exceptionId != null ? getException(exceptionId) : null;
        String prompt = "TASK: REVIEWER_NOTES\nLOAN_ID: " + loan.getLoanId()
                + "\nGenerate a short, professional reviewer note summarizing the state of this exception.";
        return callAndPersist(loan, exception, AiRecommendationType.REVIEWER_NOTES, prompt, null, null, requester);
    }

    @Transactional
    public AiRecommendationDto classifySeverity(String loanId, Long exceptionId, User requester) {
        Loan loan = getLoan(loanId);
        ExceptionRecord exception = exceptionId != null ? getException(exceptionId) : null;
        long criticalCount = validationResultRepository.findByLoanRefIdAndPassedFalseOrderByCreatedAtDesc(loan.getId())
                .stream().filter(r -> r.getSeverity().name().equals("CRITICAL")).count();
        String prompt = "TASK: SEVERITY_CLASSIFICATION\nLOAN_ID: " + loan.getLoanId()
                + "\nCRITICAL_FAILURES: " + criticalCount
                + "\nClassify the overall severity of this loan's open exception as CRITICAL, WARNING, or INFO.";
        return callAndPersist(loan, exception, AiRecommendationType.SEVERITY_CLASSIFICATION, prompt, null, null, requester);
    }

    /** Batch-level summary is not tied to one loan_id (schema requires loan_ref_id), so it is
     *  called and returned directly rather than persisted to ai_recommendations. Documented as a
     *  known limitation in README.md. */
    @Transactional(readOnly = true)
    public String summarizeOpenExceptions() {
        long openCount = exceptionRepository.countByStatus(com.intain.loanverify.entity.enums.ExceptionStatus.OPEN);
        String prompt = "TASK: SUMMARY\nEXCEPTION_COUNT: " + openCount
                + "\nSummarize the current batch of open exceptions for a reviewer.";
        return aiProvider.complete(prompt);
    }

    @Transactional
    public AiRecommendationDto decide(Long recommendationId, User reviewer, String decision, String editedValue, String reviewerComment) {
        AiRecommendation rec = aiRecommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("No AI recommendation found with id " + recommendationId));

        AiReviewerDecision parsed;
        try {
            parsed = AiReviewerDecision.valueOf(decision.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("decision must be one of ACCEPTED, REJECTED, EDITED");
        }
        if (parsed == AiReviewerDecision.PENDING) {
            throw new BadRequestException("decision cannot be set back to PENDING");
        }

        rec.setReviewerDecision(parsed);
        rec.setReviewer(reviewer);
        rec.setDecidedAt(OffsetDateTime.now());
        aiRecommendationRepository.save(rec);

        // The only path by which AI output ever touches loan data: an explicit human ACCEPT/EDIT.
        if ((parsed == AiReviewerDecision.ACCEPTED || parsed == AiReviewerDecision.EDITED)
                && rec.getSuggestedField() != null) {
            String valueToApply = parsed == AiReviewerDecision.EDITED ? editedValue : rec.getSuggestedValue();
            if (valueToApply != null) {
                applyToLoan(rec.getLoanRef(), rec.getSuggestedField(), valueToApply);
            }
        }

        auditService.log("AI_RECOMMENDATION_DECIDED", rec.getLoanRef(), "AiRecommendation", rec.getId(),
                reviewer, reviewer.getRole().name(),
                "Reviewer marked AI recommendation " + recommendationId + " as " + parsed + ".",
                Map.of("decision", parsed.name()));

        return AiRecommendationDto.from(rec);
    }

    // -------------------------------------------------------------------

    private AiRecommendationDto callAndPersist(Loan loan, ExceptionRecord exception, AiRecommendationType type,
                                                String prompt, String suggestedField, String suggestedValue, User requester) {
        String response = aiProvider.complete(prompt);

        AiRecommendation rec = AiRecommendation.builder()
                .loanRef(loan)
                .exception(exception)
                .recommendationType(type)
                .modelName(aiProvider.getModelName())
                .promptText(prompt)
                .responseText(response)
                .suggestedField(suggestedField)
                .suggestedValue(suggestedValue)
                .reviewerDecision(AiReviewerDecision.PENDING)
                .build();
        rec = aiRecommendationRepository.save(rec);

        auditService.log("AI_RECOMMENDATION_GENERATED", loan, "AiRecommendation", rec.getId(),
                requester, requester.getRole().name(),
                type + " recommendation generated for loan " + loan.getLoanId() + " using " + aiProvider.getModelName() + ".",
                Map.of("recommendationType", type.name(), "model", aiProvider.getModelName()));

        return AiRecommendationDto.from(rec);
    }

    private void applyToLoan(Loan loan, String fieldName, String value) {
        switch (fieldName) {
            case "payment_status" -> loan.setPaymentStatus(value);
            case "borrower_state" -> loan.setBorrowerState(value);
            case "document_status" -> loan.setDocumentStatus(value);
            case "current_balance" -> loan.setCurrentBalance(new java.math.BigDecimal(value));
            case "credit_grade" -> loan.setCreditGrade(value);
            default -> { /* unrecognized field name: leave loan untouched rather than guess */ }
        }
        loanRepository.save(loan);
    }

    private Loan getLoan(String loanId) {
        return loanRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("No loan found with loan_id " + loanId));
    }

    private ExceptionRecord getException(Long id) {
        return exceptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No exception found with id " + id));
    }

    private ValidationResult latestFailure(Long loanRefId) {
        List<ValidationResult> failures = validationResultRepository
                .findByLoanRefIdAndPassedFalseOrderByCreatedAtDesc(loanRefId);
        return failures.isEmpty() ? null : failures.get(0);
    }

    private String extractTapeSide(String detail) {
        return detail == null ? "unknown" : detail;
    }

    private String extractUpdateSide(String detail) {
        return detail == null ? "unknown" : detail;
    }
}
