package com.intain.loanverify.dto.upload;

import com.intain.loanverify.entity.UploadedFile;

import java.time.OffsetDateTime;

public record UploadedFileSummaryDto(
        Long id,
        String fileName,
        String fileType,
        String uploadedByEmail,
        int totalRows,
        int successfulRows,
        int failedRows,
        String status,
        OffsetDateTime uploadedAt,
        OffsetDateTime completedAt
) {
    public static UploadedFileSummaryDto from(UploadedFile f) {
        return new UploadedFileSummaryDto(
                f.getId(), f.getFileName(), f.getFileType().name(),
                f.getUploadedBy() != null ? f.getUploadedBy().getEmail() : null,
                f.getTotalRows(), f.getSuccessfulRows(), f.getFailedRows(),
                f.getStatus().name(), f.getUploadedAt(), f.getCompletedAt()
        );
    }
}
