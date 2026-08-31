package com.intain.loanverify.controller;

import com.intain.loanverify.dto.audit.AuditLogDto;
import com.intain.loanverify.exception.ResourceNotFoundException;
import com.intain.loanverify.repository.AuditLogRepository;
import com.intain.loanverify.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('DATA_CONSUMER', 'REVIEWER', 'DATA_OPERATOR')")
public class AuditController {

    private final AuditLogRepository auditLogRepository;
    private final LoanRepository loanRepository;

    @GetMapping("/{loanId}")
    public ResponseEntity<List<AuditLogDto>> forLoan(@PathVariable String loanId) {
        var loan = loanRepository.findByLoanId(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("No loan found with loan_id " + loanId));
        List<AuditLogDto> result = auditLogRepository.findByLoanRefIdOrderByCreatedAtAsc(loan.getId())
                .stream().map(AuditLogDto::from).toList();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/recent/all")
    public ResponseEntity<List<AuditLogDto>> recent() {
        List<AuditLogDto> result = auditLogRepository.findTop200ByOrderByCreatedAtDesc()
                .stream().map(AuditLogDto::from).toList();
        return ResponseEntity.ok(result);
    }
}
