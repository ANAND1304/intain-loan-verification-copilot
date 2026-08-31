package com.intain.loanverify.entity;

import com.intain.loanverify.entity.enums.LoanStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "loans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_id", nullable = false, unique = true, length = 100)
    private String loanId;

    @Column(name = "borrower_id", length = 100)
    private String borrowerId;

    @Column(name = "loan_type", length = 100)
    private String loanType;

    @Column(name = "origination_date")
    private LocalDate originationDate;

    @Column(name = "maturity_date")
    private LocalDate maturityDate;

    @Column(name = "original_principal", precision = 15, scale = 2)
    private BigDecimal originalPrincipal;

    @Column(name = "current_balance", precision = 15, scale = 2)
    private BigDecimal currentBalance;

    @Column(name = "interest_rate", precision = 6, scale = 3)
    private BigDecimal interestRate;

    @Column(name = "term_months")
    private Integer termMonths;

    @Column(name = "borrower_state", length = 2)
    private String borrowerState;

    @Column(name = "loan_purpose", length = 100)
    private String loanPurpose;

    @Column(name = "credit_grade", length = 10)
    private String creditGrade;

    @Column(name = "employment_length", length = 50)
    private String employmentLength;

    @Column(name = "income_band", length = 50)
    private String incomeBand;

    @Column(name = "payment_status", length = 50)
    private String paymentStatus;

    @Column(name = "days_past_due")
    private Integer daysPastDue;

    @Column(name = "servicer_name", length = 150)
    private String servicerName;

    @Column(name = "last_payment_date")
    private LocalDate lastPaymentDate;

    @Column(name = "last_updated_at")
    private OffsetDateTime lastUpdatedAt;

    @Column(name = "document_status", length = 50)
    private String documentStatus;

    @Column(name = "source_system", length = 100)
    private String sourceSystem;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_status", nullable = false, length = 32)
    @Builder.Default
    private LoanStatus currentStatus = LoanStatus.PENDING_VALIDATION;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "latest_upload_id")
    private UploadedFile latestUpload;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}
