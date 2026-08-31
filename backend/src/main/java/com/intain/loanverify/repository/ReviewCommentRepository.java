package com.intain.loanverify.repository;

import com.intain.loanverify.entity.ReviewComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewCommentRepository extends JpaRepository<ReviewComment, Long> {
    List<ReviewComment> findByExceptionIdOrderByCreatedAtAsc(Long exceptionId);
    List<ReviewComment> findByLoanRefIdOrderByCreatedAtAsc(Long loanRefId);
    List<ReviewComment> findTop50ByReviewerIdOrderByCreatedAtDesc(Long reviewerId);
}
