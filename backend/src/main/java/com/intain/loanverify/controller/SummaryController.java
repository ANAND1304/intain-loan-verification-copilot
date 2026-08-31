package com.intain.loanverify.controller;

import com.intain.loanverify.dto.summary.SummaryDto;
import com.intain.loanverify.service.summary.SummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/summary")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('DATA_OPERATOR', 'REVIEWER', 'DATA_CONSUMER')")
public class SummaryController {

    private final SummaryService summaryService;

    @GetMapping
    public ResponseEntity<SummaryDto> summary() {
        return ResponseEntity.ok(summaryService.build());
    }
}
