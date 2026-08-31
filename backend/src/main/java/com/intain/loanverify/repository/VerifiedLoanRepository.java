package com.intain.loanverify.repository;

import com.intain.loanverify.entity.VerifiedLoan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VerifiedLoanRepository extends JpaRepository<VerifiedLoan, Long> {

    Optional<VerifiedLoan> findByLoanRefId(Long loanRefId);

    @Query("""
           SELECT v FROM VerifiedLoan v
           JOIN v.loanRef l
           WHERE (:search IS NULL OR l.loanId ILIKE CONCAT('%', CAST(:search AS text), '%'))
           ORDER BY v.verifiedAt DESC
           """)
    Page<VerifiedLoan> search(@Param("search") String search, Pageable pageable);

    long count();
}
