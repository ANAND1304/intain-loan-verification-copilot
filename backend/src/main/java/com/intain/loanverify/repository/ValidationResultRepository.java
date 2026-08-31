package com.intain.loanverify.repository;

import com.intain.loanverify.entity.ValidationResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ValidationResultRepository extends JpaRepository<ValidationResult, Long> {
    List<ValidationResult> findByLoanRefIdOrderByCreatedAtDesc(Long loanRefId);
    List<ValidationResult> findByLoanRefIdAndPassedFalseOrderByCreatedAtDesc(Long loanRefId);
    long countByPassedFalse();
    long countByLoanRefIdAndPassedFalse(Long loanRefId);
}
