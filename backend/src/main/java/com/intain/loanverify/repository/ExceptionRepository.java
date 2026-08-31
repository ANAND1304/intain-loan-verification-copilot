package com.intain.loanverify.repository;

import com.intain.loanverify.entity.ExceptionRecord;
import com.intain.loanverify.entity.enums.ExceptionStatus;
import com.intain.loanverify.entity.enums.Severity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExceptionRepository extends JpaRepository<ExceptionRecord, Long> {

    Optional<ExceptionRecord> findByLoanRefIdAndStatusIn(Long loanRefId, List<ExceptionStatus> statuses);

    @Query("""
           SELECT e FROM ExceptionRecord e
           JOIN e.loanRef l
           WHERE (:status IS NULL OR e.status = :status)
             AND (:severity IS NULL OR e.severity = :severity)
             AND (:exceptionType IS NULL OR e.exceptionType = :exceptionType)
             AND (:search IS NULL
                  OR l.loanId ILIKE CONCAT('%', CAST(:search AS text), '%')
                  OR l.borrowerId ILIKE CONCAT('%', CAST(:search AS text), '%'))
           ORDER BY e.createdAt DESC
           """)
    Page<ExceptionRecord> search(@Param("status") ExceptionStatus status,
                                  @Param("severity") Severity severity,
                                  @Param("exceptionType") String exceptionType,
                                  @Param("search") String search,
                                  Pageable pageable);

    long countByStatus(ExceptionStatus status);

    List<ExceptionRecord> findByLoanRefIdOrderByCreatedAtDesc(Long loanRefId);
}
