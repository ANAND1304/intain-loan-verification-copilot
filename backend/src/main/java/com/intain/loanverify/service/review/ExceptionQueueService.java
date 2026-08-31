package com.intain.loanverify.service.review;

import com.intain.loanverify.dto.exceptionqueue.ExceptionDto;
import com.intain.loanverify.dto.exceptionqueue.ReviewCommentDto;
import com.intain.loanverify.entity.*;
import com.intain.loanverify.entity.enums.*;
import com.intain.loanverify.exception.BadRequestException;
import com.intain.loanverify.exception.ResourceNotFoundException;
import com.intain.loanverify.repository.ExceptionRepository;
import com.intain.loanverify.repository.LoanRepository;
import com.intain.loanverify.repository.ReviewCommentRepository;
import com.intain.loanverify.service.AuditService;
import com.intain.loanverify.service.verified.VerifiedLoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExceptionQueueService {

    private final ExceptionRepository exceptionRepository;
    private final ReviewCommentRepository reviewCommentRepository;
    private final LoanRepository loanRepository;
    private final AuditService auditService;
    private final VerifiedLoanService verifiedLoanService;

    @Transactional(readOnly = true)
    public Page<ExceptionDto> search(ExceptionStatus status, Severity severity, String exceptionType,
                                      String search, Pageable pageable) {
        return exceptionRepository.search(status, severity, exceptionType, blankToNull(search), pageable)
                .map(ExceptionDto::from);
    }

    @Transactional(readOnly = true)
    public ExceptionDto getOne(Long exceptionId) {
        return ExceptionDto.from(getEntity(exceptionId));
    }

    @Transactional(readOnly = true)
    public List<ReviewCommentDto> history(Long exceptionId) {
        return reviewCommentRepository.findByExceptionIdOrderByCreatedAtAsc(exceptionId)
                .stream().map(ReviewCommentDto::from).toList();
    }

    @Transactional
    public ReviewCommentDto addComment(Long exceptionId, User reviewer, String commentText) {
        ExceptionRecord exception = getEntity(exceptionId);
        ReviewComment comment = ReviewComment.builder()
                .exception(exception)
                .loanRef(exception.getLoanRef())
                .reviewer(reviewer)
                .actionType(ReviewActionType.COMMENT)
                .commentText(commentText)
                .build();
        comment = reviewCommentRepository.save(comment);

        auditService.log("REVIEWER_COMMENT_ADDED", exception.getLoanRef(), "Exception", exception.getId(),
                reviewer, reviewer.getRole().name(), "Reviewer comment added to exception " + exceptionId + ".", null);

        return ReviewCommentDto.from(comment);
    }

    @Transactional
    public ReviewCommentDto editField(Long exceptionId, User reviewer, String fieldName, String newValue, String comment) {
        ExceptionRecord exception = getEntity(exceptionId);
        Loan loan = exception.getLoanRef();
        String oldValue = applyFieldEdit(loan, fieldName, newValue);
        loanRepository.save(loan);

        ReviewComment entry = ReviewComment.builder()
                .exception(exception)
                .loanRef(loan)
                .reviewer(reviewer)
                .actionType(ReviewActionType.FIELD_EDIT)
                .commentText(comment)
                .fieldName(fieldName)
                .oldValue(oldValue)
                .newValue(newValue)
                .build();
        entry = reviewCommentRepository.save(entry);

        auditService.log("FIELD_EDITED", loan, "Loan", loan.getId(), reviewer, reviewer.getRole().name(),
                "Field '" + fieldName + "' edited from '" + oldValue + "' to '" + newValue + "' by reviewer.",
                Map.of("fieldName", fieldName, "oldValue", String.valueOf(oldValue), "newValue", String.valueOf(newValue)));

        return ReviewCommentDto.from(entry);
    }

    @Transactional
    public ReviewCommentDto approve(Long exceptionId, User reviewer, String comment) {
        ExceptionRecord exception = getEntity(exceptionId);
        exception.setStatus(ExceptionStatus.APPROVED);
        exception.setResolvedAt(OffsetDateTime.now());
        exceptionRepository.save(exception);

        Loan loan = exception.getLoanRef();
        loan.setCurrentStatus(LoanStatus.VALID);
        loanRepository.save(loan);

        ReviewComment entry = ReviewComment.builder()
                .exception(exception).loanRef(loan).reviewer(reviewer)
                .actionType(ReviewActionType.APPROVE).commentText(comment)
                .build();
        entry = reviewCommentRepository.save(entry);

        auditService.log("APPROVED", loan, "Exception", exception.getId(), reviewer, reviewer.getRole().name(),
                "Exception " + exceptionId + " approved by reviewer.", null);

        // Approval creates the verified, hashed record - this is the payoff of the whole workflow.
        verifiedLoanService.createVerifiedRecord(loan, entry, reviewer);

        return ReviewCommentDto.from(entry);
    }

    @Transactional
    public ReviewCommentDto reject(Long exceptionId, User reviewer, String comment) {
        ExceptionRecord exception = getEntity(exceptionId);
        exception.setStatus(ExceptionStatus.REJECTED);
        exception.setResolvedAt(OffsetDateTime.now());
        exceptionRepository.save(exception);

        Loan loan = exception.getLoanRef();
        loan.setCurrentStatus(LoanStatus.REJECTED);
        loanRepository.save(loan);

        ReviewComment entry = ReviewComment.builder()
                .exception(exception).loanRef(loan).reviewer(reviewer)
                .actionType(ReviewActionType.REJECT).commentText(comment)
                .build();
        entry = reviewCommentRepository.save(entry);

        auditService.log("REJECTED", loan, "Exception", exception.getId(), reviewer, reviewer.getRole().name(),
                "Exception " + exceptionId + " rejected by reviewer.", null);

        return ReviewCommentDto.from(entry);
    }

    @Transactional
    public ReviewCommentDto requestCorrection(Long exceptionId, User reviewer, String comment) {
        ExceptionRecord exception = getEntity(exceptionId);
        exception.setStatus(ExceptionStatus.CORRECTION_REQUESTED);
        exceptionRepository.save(exception);

        Loan loan = exception.getLoanRef();
        loan.setCurrentStatus(LoanStatus.CORRECTION_REQUESTED);
        loanRepository.save(loan);

        ReviewComment entry = ReviewComment.builder()
                .exception(exception).loanRef(loan).reviewer(reviewer)
                .actionType(ReviewActionType.REQUEST_CORRECTION).commentText(comment)
                .build();
        entry = reviewCommentRepository.save(entry);

        auditService.log("CORRECTION_REQUESTED", loan, "Exception", exception.getId(), reviewer, reviewer.getRole().name(),
                "Correction requested on exception " + exceptionId + ".", null);

        return ReviewCommentDto.from(entry);
    }

    private String applyFieldEdit(Loan loan, String fieldName, String newValue) {
        return switch (fieldName) {
            case "borrower_state" -> { String old = loan.getBorrowerState(); loan.setBorrowerState(newValue); yield old; }
            case "payment_status" -> { String old = loan.getPaymentStatus(); loan.setPaymentStatus(newValue); yield old; }
            case "document_status" -> { String old = loan.getDocumentStatus(); loan.setDocumentStatus(newValue); yield old; }
            case "days_past_due" -> {
                String old = String.valueOf(loan.getDaysPastDue());
                loan.setDaysPastDue(newValue == null ? null : Integer.valueOf(newValue));
                yield old;
            }
            case "current_balance" -> {
                String old = String.valueOf(loan.getCurrentBalance());
                loan.setCurrentBalance(newValue == null ? null : new java.math.BigDecimal(newValue));
                yield old;
            }
            case "credit_grade" -> { String old = loan.getCreditGrade(); loan.setCreditGrade(newValue); yield old; }
            default -> throw new BadRequestException("Field '" + fieldName + "' is not editable through this endpoint.");
        };
    }

    private ExceptionRecord getEntity(Long id) {
        return exceptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No exception found with id " + id));
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
