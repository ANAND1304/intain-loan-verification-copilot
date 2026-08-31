package com.intain.loanverify.controller;

import com.intain.loanverify.dto.loan.LoanDetailDto;
import com.intain.loanverify.dto.loan.LoanDto;
import com.intain.loanverify.entity.enums.LoanStatus;
import com.intain.loanverify.service.loan.LoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('DATA_OPERATOR', 'REVIEWER', 'DATA_CONSUMER')")
public class LoanController {

    private final LoanService loanService;

    @GetMapping
    public ResponseEntity<Page<LoanDto>> list(@RequestParam(required = false) String loanId,
                                               @RequestParam(required = false) String borrowerId,
                                               @RequestParam(required = false) LoanStatus status,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "25") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
        return ResponseEntity.ok(loanService.search(loanId, borrowerId, status, pageable));
    }

    @GetMapping("/{loanId}")
    public ResponseEntity<LoanDetailDto> getOne(@PathVariable String loanId) {
        return ResponseEntity.ok(loanService.getDetail(loanId));
    }
}
