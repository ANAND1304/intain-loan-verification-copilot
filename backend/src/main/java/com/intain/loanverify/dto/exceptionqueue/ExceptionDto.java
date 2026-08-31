package com.intain.loanverify.dto.exceptionqueue;

import com.intain.loanverify.entity.ExceptionRecord;

import java.time.OffsetDateTime;

public record ExceptionDto(
        Long id,
        String loanId,
        String borrowerId,
        String exceptionType,
        String severity,
        String status,
        String summary,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ExceptionDto from(ExceptionRecord e) {
        return new ExceptionDto(
                e.getId(), e.getLoanRef().getLoanId(), e.getLoanRef().getBorrowerId(),
                e.getExceptionType(), e.getSeverity().name(), e.getStatus().name(),
                e.getSummary(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
