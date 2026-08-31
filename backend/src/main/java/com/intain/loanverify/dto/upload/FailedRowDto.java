package com.intain.loanverify.dto.upload;

public record FailedRowDto(
        int rowNumber,
        String loanId,
        String reason,
        String rawData
) {}
