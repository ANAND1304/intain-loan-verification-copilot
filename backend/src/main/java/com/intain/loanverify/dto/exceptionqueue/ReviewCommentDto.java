package com.intain.loanverify.dto.exceptionqueue;

import com.intain.loanverify.entity.ReviewComment;

import java.time.OffsetDateTime;

public record ReviewCommentDto(
        Long id,
        Long exceptionId,
        String loanId,
        String reviewerEmail,
        String actionType,
        String commentText,
        String fieldName,
        String oldValue,
        String newValue,
        OffsetDateTime createdAt
) {
    public static ReviewCommentDto from(ReviewComment c) {
        return new ReviewCommentDto(
                c.getId(), c.getException().getId(), c.getLoanRef().getLoanId(),
                c.getReviewer().getEmail(), c.getActionType().name(), c.getCommentText(),
                c.getFieldName(), c.getOldValue(), c.getNewValue(), c.getCreatedAt()
        );
    }
}
