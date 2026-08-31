package com.intain.loanverify.dto.upload;

import java.time.OffsetDateTime;
import java.util.List;

public record UploadSummaryResponse(
        Long uploadedFileId,
        String fileName,
        String fileType,
        int totalRows,
        int successfulRows,
        int failedRows,
        String status,
        OffsetDateTime uploadedAt,
        List<FailedRowDto> failedRowSamples
) {}
