package com.intain.loanverify.repository;

import com.intain.loanverify.entity.UploadedFile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;

import java.util.List;

public interface UploadedFileRepository extends JpaRepository<UploadedFile, Long> {

    @EntityGraph(attributePaths = "uploadedBy")
    List<UploadedFile> findAllByOrderByUploadedAtDesc();

    @EntityGraph(attributePaths = "uploadedBy")
    List<UploadedFile> findByUploadedById(Long userId, Sort sort);
}