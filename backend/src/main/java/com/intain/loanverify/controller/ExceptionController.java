package com.intain.loanverify.controller;

import com.intain.loanverify.dto.exceptionqueue.*;
import com.intain.loanverify.entity.enums.ExceptionStatus;
import com.intain.loanverify.entity.enums.Severity;
import com.intain.loanverify.security.UserPrincipal;
import com.intain.loanverify.service.AuthUserResolver;
import com.intain.loanverify.service.review.ExceptionQueueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exceptions")
@RequiredArgsConstructor
public class ExceptionController {

    private final ExceptionQueueService exceptionQueueService;
    private final AuthUserResolver authUserResolver;

    @PreAuthorize("hasAnyRole('REVIEWER', 'DATA_OPERATOR', 'DATA_CONSUMER')")
    @GetMapping
    public ResponseEntity<Page<ExceptionDto>> list(@RequestParam(required = false) ExceptionStatus status,
                                                     @RequestParam(required = false) Severity severity,
                                                     @RequestParam(required = false) String exceptionType,
                                                     @RequestParam(required = false) String search,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "25") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(exceptionQueueService.search(status, severity, exceptionType, search, pageable));
    }

    @PreAuthorize("hasAnyRole('REVIEWER', 'DATA_OPERATOR', 'DATA_CONSUMER')")
    @GetMapping("/{id}")
    public ResponseEntity<ExceptionDto> getOne(@PathVariable Long id) {
        return ResponseEntity.ok(exceptionQueueService.getOne(id));
    }

    @PreAuthorize("hasAnyRole('REVIEWER', 'DATA_OPERATOR', 'DATA_CONSUMER')")
    @GetMapping("/{id}/history")
    public ResponseEntity<List<ReviewCommentDto>> history(@PathVariable Long id) {
        return ResponseEntity.ok(exceptionQueueService.history(id));
    }

    @PreAuthorize("hasRole('REVIEWER')")
    @PostMapping("/{id}/comments")
    public ResponseEntity<ReviewCommentDto> comment(@PathVariable Long id, @Valid @RequestBody CommentRequest request,
                                                      @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(exceptionQueueService.addComment(id, authUserResolver.resolve(principal), request.commentText()));
    }

    @PreAuthorize("hasRole('REVIEWER')")
    @PutMapping("/{id}/fields")
    public ResponseEntity<ReviewCommentDto> editField(@PathVariable Long id, @Valid @RequestBody FieldEditRequest request,
                                                        @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(exceptionQueueService.editField(id, authUserResolver.resolve(principal),
                request.fieldName(), request.newValue(), request.comment()));
    }

    @PreAuthorize("hasRole('REVIEWER')")
    @PostMapping("/{id}/approve")
    public ResponseEntity<ReviewCommentDto> approve(@PathVariable Long id, @RequestBody(required = false) DecisionRequest request,
                                                       @AuthenticationPrincipal UserPrincipal principal) {
        String comment = request != null ? request.comment() : null;
        return ResponseEntity.ok(exceptionQueueService.approve(id, authUserResolver.resolve(principal), comment));
    }

    @PreAuthorize("hasRole('REVIEWER')")
    @PostMapping("/{id}/reject")
    public ResponseEntity<ReviewCommentDto> reject(@PathVariable Long id, @RequestBody(required = false) DecisionRequest request,
                                                      @AuthenticationPrincipal UserPrincipal principal) {
        String comment = request != null ? request.comment() : null;
        return ResponseEntity.ok(exceptionQueueService.reject(id, authUserResolver.resolve(principal), comment));
    }

    @PreAuthorize("hasRole('REVIEWER')")
    @PostMapping("/{id}/request-correction")
    public ResponseEntity<ReviewCommentDto> requestCorrection(@PathVariable Long id, @RequestBody(required = false) DecisionRequest request,
                                                                 @AuthenticationPrincipal UserPrincipal principal) {
        String comment = request != null ? request.comment() : null;
        return ResponseEntity.ok(exceptionQueueService.requestCorrection(id, authUserResolver.resolve(principal), comment));
    }
}
