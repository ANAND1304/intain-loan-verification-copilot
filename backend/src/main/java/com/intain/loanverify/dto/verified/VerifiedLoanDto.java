package com.intain.loanverify.dto.verified;

import com.intain.loanverify.entity.VerifiedLoan;

import java.time.OffsetDateTime;

public record VerifiedLoanDto(
        Long id,
        String loanId,
        String canonicalData,
        String sourceFileName,
        String validationSummary,
        String verifiedByEmail,
        OffsetDateTime verifiedAt,
        String recordHash,
        OffsetDateTime exportedAt
) {
    public static VerifiedLoanDto from(VerifiedLoan v) {
        return new VerifiedLoanDto(
                v.getId(), v.getLoanRef().getLoanId(), v.getCanonicalData(),
                v.getSourceFileReference() != null ? v.getSourceFileReference().getFileName() : null,
                v.getValidationSummary(), v.getVerifiedBy().getEmail(), v.getVerifiedAt(),
                v.getRecordHash(), v.getExportedAt()
        );
    }
}
