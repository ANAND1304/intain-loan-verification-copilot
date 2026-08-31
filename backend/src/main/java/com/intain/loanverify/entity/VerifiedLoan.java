package com.intain.loanverify.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Entity
@Table(name = "verified_loans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerifiedLoan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_ref_id", nullable = false, unique = true)
    private Loan loanRef;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "canonical_data", nullable = false, columnDefinition = "jsonb")
    private String canonicalData;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_file_reference")
    private UploadedFile sourceFileReference;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "validation_summary", nullable = false, columnDefinition = "jsonb")
    private String validationSummary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_comment_id")
    private ReviewComment reviewComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ai_recommendation_id")
    private AiRecommendation aiRecommendation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by", nullable = false)
    private User verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private OffsetDateTime verifiedAt;

    @Column(name = "record_hash", nullable = false, length = 64)
    private String recordHash;

    @Column(name = "exported_at")
    private OffsetDateTime exportedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (verifiedAt == null) verifiedAt = now;
        createdAt = now;
    }
}
