package com.intain.loanverify.entity;

import com.intain.loanverify.entity.enums.ImportStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Entity
@Table(name = "source_lineage")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SourceLineage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_file_id", nullable = false)
    private UploadedFile uploadedFile;

    @Column(name = "loan_id", length = 100)
    private String loanId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_ref_id")
    private Loan loanRef;

    @Column(name = "source_row_number", nullable = false)
    private Integer sourceRowNumber;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_row_data", nullable = false, columnDefinition = "jsonb")
    private String rawRowData;

    @Enumerated(EnumType.STRING)
    @Column(name = "import_status", nullable = false, length = 32)
    private ImportStatus importStatus;

    @Column(name = "failure_reason", columnDefinition = "text")
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
