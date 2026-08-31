package com.intain.loanverify.dto.loan;

import com.intain.loanverify.entity.Loan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record LoanDto(
        Long id,
        String loanId,
        String borrowerId,
        String loanType,
        LocalDate originationDate,
        LocalDate maturityDate,
        BigDecimal originalPrincipal,
        BigDecimal currentBalance,
        BigDecimal interestRate,
        Integer termMonths,
        String borrowerState,
        String loanPurpose,
        String creditGrade,
        String employmentLength,
        String incomeBand,
        String paymentStatus,
        Integer daysPastDue,
        String servicerName,
        LocalDate lastPaymentDate,
        OffsetDateTime lastUpdatedAt,
        String documentStatus,
        String sourceSystem,
        String currentStatus,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static LoanDto from(Loan l) {
        return new LoanDto(
                l.getId(), l.getLoanId(), l.getBorrowerId(), l.getLoanType(),
                l.getOriginationDate(), l.getMaturityDate(), l.getOriginalPrincipal(),
                l.getCurrentBalance(), l.getInterestRate(), l.getTermMonths(),
                l.getBorrowerState(), l.getLoanPurpose(), l.getCreditGrade(),
                l.getEmploymentLength(), l.getIncomeBand(), l.getPaymentStatus(),
                l.getDaysPastDue(), l.getServicerName(), l.getLastPaymentDate(),
                l.getLastUpdatedAt(), l.getDocumentStatus(), l.getSourceSystem(),
                l.getCurrentStatus().name(), l.getCreatedAt(), l.getUpdatedAt()
        );
    }
}
