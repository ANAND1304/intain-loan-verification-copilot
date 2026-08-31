package com.intain.loanverify.repository;

import com.intain.loanverify.entity.SourceLineage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SourceLineageRepository extends JpaRepository<SourceLineage, Long> {
    List<SourceLineage> findByUploadedFileIdOrderBySourceRowNumberAsc(Long uploadedFileId);
    List<SourceLineage> findByLoanIdOrderByCreatedAtAsc(String loanId);
    List<SourceLineage> findByLoanRefIdOrderByCreatedAtAsc(Long loanRefId);
}
