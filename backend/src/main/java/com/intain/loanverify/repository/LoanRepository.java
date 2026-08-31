package com.intain.loanverify.repository;

import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.entity.enums.LoanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    Optional<Loan> findByLoanId(String loanId);

    boolean existsByLoanId(String loanId);

    Page<Loan> findByCurrentStatus(LoanStatus status, Pageable pageable);

    @Query("""
           SELECT l FROM Loan l
           WHERE (:loanId IS NULL OR l.loanId ILIKE CONCAT('%', CAST(:loanId AS text), '%'))
  AND (:borrowerId IS NULL OR l.borrowerId ILIKE CONCAT('%', CAST(:borrowerId AS text), '%'))
             AND (:status IS NULL OR l.currentStatus = :status)
           """)
    Page<Loan> search(@Param("loanId") String loanId,
                       @Param("borrowerId") String borrowerId,
                       @Param("status") LoanStatus status,
                       Pageable pageable);

    long countByCurrentStatus(LoanStatus status);

    List<Loan> findTop500ByCurrentStatusOrderByUpdatedAtDesc(LoanStatus status);
}
