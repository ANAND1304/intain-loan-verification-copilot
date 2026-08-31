package com.intain.loanverify.entity;

import com.intain.loanverify.entity.enums.AiRecommendationType;
import com.intain.loanverify.entity.enums.AiReviewerDecision;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "ai_recommendations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_ref_id", nullable = false)
    private Loan loanRef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exception_id")
    private ExceptionRecord exception;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommendation_type", nullable = false, length = 32)
    private AiRecommendationType recommendationType;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @Column(name = "prompt_text", nullable = false, columnDefinition = "text")
    private String promptText;

    @Column(name = "response_text", nullable = false, columnDefinition = "text")
    private String responseText;

    @Column(name = "suggested_field", length = 100)
    private String suggestedField;

    @Column(name = "suggested_value", columnDefinition = "text")
    private String suggestedValue;

    @Column(precision = 4, scale = 3)
    private BigDecimal confidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "reviewer_decision", nullable = false, length = 16)
    @Builder.Default
    private AiReviewerDecision reviewerDecision = AiReviewerDecision.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id")
    private User reviewer;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
