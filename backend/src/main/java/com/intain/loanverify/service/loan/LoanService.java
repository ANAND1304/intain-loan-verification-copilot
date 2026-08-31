package com.intain.loanverify.service.loan;

import com.intain.loanverify.dto.ai.AiRecommendationDto;
import com.intain.loanverify.dto.exceptionqueue.ReviewCommentDto;
import com.intain.loanverify.dto.loan.LoanDetailDto;
import com.intain.loanverify.dto.loan.LoanDto;
import com.intain.loanverify.dto.validation.ValidationResultDto;
import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.entity.enums.ExceptionStatus;
import com.intain.loanverify.entity.enums.LoanStatus;
import com.intain.loanverify.exception.ResourceNotFoundException;
import com.intain.loanverify.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final ValidationResultRepository validationResultRepository;
    private final ReviewCommentRepository reviewCommentRepository;
    private final AiRecommendationRepository aiRecommendationRepository;
    private final ExceptionRepository exceptionRepository;

    @Transactional(readOnly = true)
    public Page<LoanDto> search(String loanId, String borrowerId, LoanStatus status, Pageable pageable) {
        return loanRepository.search(
                        blankToNull(loanId), blankToNull(borrowerId), status, pageable)
                .map(LoanDto::from);
    }

    @Transactional(readOnly = true)
    public LoanDetailDto getDetail(String loanId) {
        Loan loan = loanRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("No loan found with loan_id " + loanId));

        List<ValidationResultDto> validationResults = validationResultRepository
                .findByLoanRefIdOrderByCreatedAtDesc(loan.getId())
                .stream().map(ValidationResultDto::from).toList();

        List<ReviewCommentDto> reviewHistory = reviewCommentRepository
                .findByLoanRefIdOrderByCreatedAtAsc(loan.getId())
                .stream().map(ReviewCommentDto::from).toList();

        List<AiRecommendationDto> aiRecommendations = aiRecommendationRepository
                .findByLoanRefIdOrderByCreatedAtDesc(loan.getId())
                .stream().map(AiRecommendationDto::from).toList();

        Long openExceptionId = exceptionRepository
                .findByLoanRefIdAndStatusIn(loan.getId(), List.of(ExceptionStatus.OPEN, ExceptionStatus.IN_REVIEW))
                .map(e -> e.getId())
                .orElse(null);

        return new LoanDetailDto(LoanDto.from(loan), validationResults, reviewHistory, aiRecommendations, openExceptionId);
    }

    public Loan getEntityByLoanId(String loanId) {
        return loanRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("No loan found with loan_id " + loanId));
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
