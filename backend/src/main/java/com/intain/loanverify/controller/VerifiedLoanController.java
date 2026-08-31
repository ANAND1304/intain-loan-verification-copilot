package com.intain.loanverify.controller;

import com.intain.loanverify.dto.verified.VerifiedLoanDto;
import com.intain.loanverify.security.UserPrincipal;
import com.intain.loanverify.service.AuthUserResolver;
import com.intain.loanverify.service.verified.VerifiedLoanService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/verified-loans")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('DATA_CONSUMER', 'REVIEWER', 'DATA_OPERATOR')")
public class VerifiedLoanController {

    private final VerifiedLoanService verifiedLoanService;
    private final AuthUserResolver authUserResolver;

    @GetMapping
    public ResponseEntity<Page<VerifiedLoanDto>> list(@RequestParam(required = false) String search,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "25") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "verifiedAt"));
        return ResponseEntity.ok(verifiedLoanService.search(search, pageable));
    }

    @GetMapping("/{loanId}")
    public ResponseEntity<VerifiedLoanDto> getOne(@PathVariable String loanId) {
        return ResponseEntity.ok(verifiedLoanService.getByLoanId(loanId));
    }

    @PostMapping("/{loanId}/export")
    public ResponseEntity<VerifiedLoanDto> export(@PathVariable String loanId, @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(verifiedLoanService.export(loanId, authUserResolver.resolve(principal)));
    }
}
