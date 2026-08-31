package com.intain.loanverify.service.verified;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.intain.loanverify.dto.loan.LoanDto;
import com.intain.loanverify.dto.validation.ValidationResultDto;
import com.intain.loanverify.dto.verified.VerifiedLoanDto;
import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.entity.ReviewComment;
import com.intain.loanverify.entity.User;
import com.intain.loanverify.entity.VerifiedLoan;
import com.intain.loanverify.entity.enums.LoanStatus;
import com.intain.loanverify.exception.ResourceNotFoundException;
import com.intain.loanverify.repository.AiRecommendationRepository;
import com.intain.loanverify.repository.LoanRepository;
import com.intain.loanverify.repository.ValidationResultRepository;
import com.intain.loanverify.repository.VerifiedLoanRepository;
import com.intain.loanverify.service.AuditService;
import com.intain.loanverify.service.HashingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class VerifiedLoanService {

    private final VerifiedLoanRepository verifiedLoanRepository;
    private final ValidationResultRepository validationResultRepository;
    private final AiRecommendationRepository aiRecommendationRepository;
    private final LoanRepository loanRepository;
    private final HashingService hashingService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    /**
     * Canonical JSON is built with sorted keys via a TreeMap and Jackson's
     * ORDER_MAP_ENTRIES_BY_KEYS, so the same loan state always serializes to
     * the exact same bytes - a prerequisite for the hash to be a meaningful
     * "did anything change" signal rather than noise from key ordering.
     */
    @Transactional
    public VerifiedLoan createVerifiedRecord(Loan loan, ReviewComment approvalComment, User verifiedBy) {
        List<ValidationResultDto> latestResults = validationResultRepository
                .findByLoanRefIdOrderByCreatedAtDesc(loan.getId())
                .stream().map(ValidationResultDto::from).toList();

        Map<String, Object> canonical = canonicalMap(loan);
        String canonicalJson = writeSortedJson(canonical);

        Map<String, Object> validationSummary = new TreeMap<>();
        validationSummary.put("totalRulesRun", latestResults.size());
        validationSummary.put("failureCount", latestResults.stream().filter(r -> !r.passed()).count());
        validationSummary.put("evaluatedAt", OffsetDateTime.now().toString());
        String validationSummaryJson = writeSortedJson(validationSummary);

        String recordHash = hashingService.sha256(canonicalJson);

        VerifiedLoan verified = verifiedLoanRepository.findByLoanRefId(loan.getId())
                .orElseGet(VerifiedLoan::new);
        verified.setLoanRef(loan);
        verified.setCanonicalData(canonicalJson);
        verified.setSourceFileReference(loan.getLatestUpload());
        verified.setValidationSummary(validationSummaryJson);
        verified.setReviewComment(approvalComment);
        verified.setAiRecommendation(latestAcceptedRecommendationOrNull(loan.getId()));
        verified.setVerifiedBy(verifiedBy);
        verified.setVerifiedAt(OffsetDateTime.now());
        verified.setRecordHash(recordHash);
        verified = verifiedLoanRepository.save(verified);

        loan.setCurrentStatus(LoanStatus.VERIFIED);
        loanRepository.save(loan);

        auditService.log("VERIFIED_RECORD_CREATED", loan, "VerifiedLoan", verified.getId(),
                verifiedBy, verifiedBy.getRole().name(),
                "Verified record created for loan " + loan.getLoanId() + " with hash " + recordHash.substring(0, 12) + "...",
                Map.of("recordHash", recordHash));

        return verified;
    }

    @Transactional(readOnly = true)
    public Page<VerifiedLoanDto> search(String search, Pageable pageable) {
        return verifiedLoanRepository.search((search == null || search.isBlank()) ? null : search, pageable)
                .map(VerifiedLoanDto::from);
    }

    @Transactional(readOnly = true)
    public VerifiedLoanDto getByLoanId(String loanId) {
        Loan loan = loanRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("No loan found with loan_id " + loanId));
        VerifiedLoan verified = verifiedLoanRepository.findByLoanRefId(loan.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Loan " + loanId + " has not been verified yet."));
        return VerifiedLoanDto.from(verified);
    }

    @Transactional
    public VerifiedLoanDto export(String loanId, User actor) {
        Loan loan = loanRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("No loan found with loan_id " + loanId));
        VerifiedLoan verified = verifiedLoanRepository.findByLoanRefId(loan.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Loan " + loanId + " has not been verified yet."));
        verified.setExportedAt(OffsetDateTime.now());
        verified = verifiedLoanRepository.save(verified);

        auditService.log("VERIFIED_RECORD_EXPORTED", loan, "VerifiedLoan", verified.getId(), actor,
                actor.getRole().name(), "Verified record for loan " + loanId + " exported.", null);

        return VerifiedLoanDto.from(verified);
    }

    private com.intain.loanverify.entity.AiRecommendation latestAcceptedRecommendationOrNull(Long loanRefId) {
        return aiRecommendationRepository.findByLoanRefIdOrderByCreatedAtDesc(loanRefId).stream()
                .filter(r -> r.getReviewerDecision() != null
                        && r.getReviewerDecision() != com.intain.loanverify.entity.enums.AiReviewerDecision.PENDING)
                .findFirst().orElse(null);
    }

    private Map<String, Object> canonicalMap(Loan l) {
        Map<String, Object> map = new TreeMap<>();
        map.put("loanId", l.getLoanId());
        map.put("borrowerId", l.getBorrowerId());
        map.put("loanType", l.getLoanType());
        map.put("originationDate", String.valueOf(l.getOriginationDate()));
        map.put("maturityDate", String.valueOf(l.getMaturityDate()));
        map.put("originalPrincipal", String.valueOf(l.getOriginalPrincipal()));
        map.put("currentBalance", String.valueOf(l.getCurrentBalance()));
        map.put("interestRate", String.valueOf(l.getInterestRate()));
        map.put("termMonths", String.valueOf(l.getTermMonths()));
        map.put("borrowerState", l.getBorrowerState());
        map.put("loanPurpose", l.getLoanPurpose());
        map.put("creditGrade", l.getCreditGrade());
        map.put("employmentLength", l.getEmploymentLength());
        map.put("incomeBand", l.getIncomeBand());
        map.put("paymentStatus", l.getPaymentStatus());
        map.put("daysPastDue", String.valueOf(l.getDaysPastDue()));
        map.put("servicerName", l.getServicerName());
        map.put("lastPaymentDate", String.valueOf(l.getLastPaymentDate()));
        map.put("documentStatus", l.getDocumentStatus());
        map.put("sourceSystem", l.getSourceSystem());
        return map;
    }

    private String writeSortedJson(Map<String, Object> map) {
        try {
            ObjectMapper sorted = objectMapper.copy().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            return sorted.writeValueAsString(map);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize canonical loan data", e);
        }
    }
}
