package com.intain.loanverify.controller;

import com.intain.loanverify.dto.ai.AiDecisionRequest;
import com.intain.loanverify.dto.ai.AiRecommendationDto;
import com.intain.loanverify.security.UserPrincipal;
import com.intain.loanverify.service.AuthUserResolver;
import com.intain.loanverify.service.ai.AiReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REVIEWER')")
public class AiController {

    private final AiReviewService aiReviewService;
    private final AuthUserResolver authUserResolver;

    @PostMapping("/loans/{loanId}/explain")
    public ResponseEntity<AiRecommendationDto> explain(@PathVariable String loanId,
                                                         @RequestParam(required = false) Long exceptionId,
                                                         @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiReviewService.explain(loanId, exceptionId, authUserResolver.resolve(principal)));
    }

    @PostMapping("/loans/{loanId}/suggest-correction")
    public ResponseEntity<AiRecommendationDto> suggestCorrection(@PathVariable String loanId,
                                                                   @RequestParam(required = false) Long exceptionId,
                                                                   @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiReviewService.suggestCorrection(loanId, exceptionId, authUserResolver.resolve(principal)));
    }

    @PostMapping("/loans/{loanId}/compare-conflict")
    public ResponseEntity<AiRecommendationDto> compareConflict(@PathVariable String loanId,
                                                                  @RequestParam(required = false) Long exceptionId,
                                                                  @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiReviewService.compareConflict(loanId, exceptionId, authUserResolver.resolve(principal)));
    }

    @PostMapping("/loans/{loanId}/reviewer-notes")
    public ResponseEntity<AiRecommendationDto> reviewerNotes(@PathVariable String loanId,
                                                                @RequestParam(required = false) Long exceptionId,
                                                                @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiReviewService.generateReviewerNotes(loanId, exceptionId, authUserResolver.resolve(principal)));
    }

    @PostMapping("/loans/{loanId}/classify-severity")
    public ResponseEntity<AiRecommendationDto> classifySeverity(@PathVariable String loanId,
                                                                   @RequestParam(required = false) Long exceptionId,
                                                                   @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiReviewService.classifySeverity(loanId, exceptionId, authUserResolver.resolve(principal)));
    }

    @GetMapping("/exceptions/summary")
    public ResponseEntity<Map<String, String>> summarizeOpenExceptions() {
        return ResponseEntity.ok(Map.of("summary", aiReviewService.summarizeOpenExceptions()));
    }

    @PostMapping("/recommendations/{id}/decision")
    public ResponseEntity<AiRecommendationDto> decide(@PathVariable Long id, @Valid @RequestBody AiDecisionRequest request,
                                                        @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(aiReviewService.decide(id, authUserResolver.resolve(principal),
                request.decision(), request.editedValue(), request.reviewerComment()));
    }
}
