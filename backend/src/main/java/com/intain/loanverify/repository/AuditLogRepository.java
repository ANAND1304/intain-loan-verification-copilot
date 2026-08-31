package com.intain.loanverify.repository;

import com.intain.loanverify.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByLoanRefIdOrderByCreatedAtAsc(Long loanRefId);
    List<AuditLog> findTop200ByOrderByCreatedAtDesc();
}
