package com.intain.loanverify.controller;

import com.intain.loanverify.dto.upload.UploadSummaryResponse;
import com.intain.loanverify.dto.upload.UploadedFileSummaryDto;
import com.intain.loanverify.repository.UploadedFileRepository;
import com.intain.loanverify.security.UserPrincipal;
import com.intain.loanverify.service.AuthUserResolver;
import com.intain.loanverify.service.ingestion.CsvIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadController {

    private final CsvIngestionService csvIngestionService;
    private final UploadedFileRepository uploadedFileRepository;
    private final AuthUserResolver authUserResolver;

    @PreAuthorize("hasRole('DATA_OPERATOR')")
    @PostMapping(value = "/loan-tape", consumes = "multipart/form-data")
    public ResponseEntity<UploadSummaryResponse> uploadLoanTape(@RequestParam("file") MultipartFile file,
                                                                 @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(csvIngestionService.importLoanTape(file, authUserResolver.resolve(principal)));
    }

    @PreAuthorize("hasRole('DATA_OPERATOR')")
    @PostMapping(value = "/servicer-update", consumes = "multipart/form-data")
    public ResponseEntity<UploadSummaryResponse> uploadServicerUpdate(@RequestParam("file") MultipartFile file,
                                                                       @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(csvIngestionService.importServicerUpdate(file, authUserResolver.resolve(principal)));
    }

    @PreAuthorize("hasRole('DATA_OPERATOR')")
    @PostMapping(value = "/document-manifest", consumes = "multipart/form-data")
    public ResponseEntity<UploadSummaryResponse> uploadDocumentManifest(@RequestParam("file") MultipartFile file,
                                                                         @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(csvIngestionService.importDocumentManifest(file, authUserResolver.resolve(principal)));
    }

    @PreAuthorize("hasAnyRole('DATA_OPERATOR', 'REVIEWER', 'DATA_CONSUMER')")
    @GetMapping("/history")
    public ResponseEntity<List<UploadedFileSummaryDto>> history() {
        List<UploadedFileSummaryDto> result = uploadedFileRepository.findAllByOrderByUploadedAtDesc()
                .stream().map(UploadedFileSummaryDto::from).toList();
        return ResponseEntity.ok(result);
    }
}
