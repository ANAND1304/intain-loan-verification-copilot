package com.intain.loanverify.repository;

import com.intain.loanverify.entity.AiRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiRecommendationRepository extends JpaRepository<AiRecommendation, Long> {
    List<AiRecommendation> findByLoanRefIdOrderByCreatedAtDesc(Long loanRefId);
    List<AiRecommendation> findByExceptionIdOrderByCreatedAtDesc(Long exceptionId);
}
