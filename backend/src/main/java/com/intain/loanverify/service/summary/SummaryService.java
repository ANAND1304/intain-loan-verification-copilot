package com.intain.loanverify.service.summary;

import com.intain.loanverify.dto.summary.SummaryDto;
import com.intain.loanverify.entity.enums.ExceptionStatus;
import com.intain.loanverify.entity.enums.LoanStatus;
import com.intain.loanverify.entity.enums.Severity;
import com.intain.loanverify.repository.ExceptionRepository;
import com.intain.loanverify.repository.LoanRepository;
import com.intain.loanverify.repository.VerifiedLoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SummaryService {

    private final LoanRepository loanRepository;
    private final ExceptionRepository exceptionRepository;
    private final VerifiedLoanRepository verifiedLoanRepository;

    @Transactional(readOnly = true)
    public SummaryDto build() {
        long total = loanRepository.count();
        long valid = loanRepository.countByCurrentStatus(LoanStatus.VALID);
        long exceptionCount = loanRepository.countByCurrentStatus(LoanStatus.EXCEPTION);
        long verified = verifiedLoanRepository.count();
        long rejected = loanRepository.countByCurrentStatus(LoanStatus.REJECTED);
        long openExceptions = exceptionRepository.countByStatus(ExceptionStatus.OPEN);
        long criticalExceptions = exceptionRepository.search(null, Severity.CRITICAL, null, null,
                org.springframework.data.domain.PageRequest.of(0, 1)).getTotalElements();

        double qualityScore = total == 0 ? 100.0 : (100.0 * (valid + verified) / total);

        Map<String, Long> bySeverity = new LinkedHashMap<>();
        for (Severity s : Severity.values()) {
            bySeverity.put(s.name(), exceptionRepository.search(ExceptionStatus.OPEN, s, null, null,
                    org.springframework.data.domain.PageRequest.of(0, 1)).getTotalElements());
        }

        Map<String, Long> byType = new LinkedHashMap<>();
        byType.put("VALIDATION_FAILURE", exceptionRepository.search(ExceptionStatus.OPEN, null, "VALIDATION_FAILURE", null,
                org.springframework.data.domain.PageRequest.of(0, 1)).getTotalElements());

        return new SummaryDto(total, valid, exceptionCount, verified, rejected, openExceptions, criticalExceptions,
                Math.round(qualityScore * 100.0) / 100.0, bySeverity, byType);
    }
}
