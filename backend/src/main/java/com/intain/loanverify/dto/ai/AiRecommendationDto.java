package com.intain.loanverify.dto.ai;

import com.intain.loanverify.entity.AiRecommendation;

import java.time.OffsetDateTime;

public record AiRecommendationDto(
        Long id,
        String loanId,
        Long exceptionId,
        String recommendationType,
        String modelName,
        String promptText,
        String responseText,
        String suggestedField,
        String suggestedValue,
        Double confidence,
        String reviewerDecision,
        String reviewerEmail,
        OffsetDateTime decidedAt,
        OffsetDateTime createdAt
) {
    public static AiRecommendationDto from(AiRecommendation r) {
        return new AiRecommendationDto(
                r.getId(), r.getLoanRef().getLoanId(), r.getException() != null ? r.getException().getId() : null,
                r.getRecommendationType().name(), r.getModelName(), r.getPromptText(), r.getResponseText(),
                r.getSuggestedField(), r.getSuggestedValue(),
                r.getConfidence() != null ? r.getConfidence().doubleValue() : null,
                r.getReviewerDecision().name(), r.getReviewer() != null ? r.getReviewer().getEmail() : null,
                r.getDecidedAt(), r.getCreatedAt()
        );
    }
}
