package com.intain.loanverify.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intain.loanverify.entity.AuditLog;
import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.entity.User;
import com.intain.loanverify.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Single choke point for writing to audit_logs. Every module (ingestion,
 * validation, exceptions, AI, verification) calls through here so the trail
 * is consistent instead of each service inventing its own logging shape.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void log(String eventType, Loan loan, String entityType, Long entityId,
                     User actor, String actorRole, String description, Map<String, Object> metadata) {
        String metadataJson = null;
        if (metadata != null && !metadata.isEmpty()) {
            try {
                metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (Exception ex) {
                log.warn("Failed to serialize audit metadata for event {}: {}", eventType, ex.getMessage());
            }
        }

        AuditLog entry = AuditLog.builder()
                .eventType(eventType)
                .loanRef(loan)
                .entityType(entityType)
                .entityId(entityId)
                .actor(actor)
                .actorRole(actorRole != null ? actorRole : (actor != null ? actor.getRole().name() : null))
                .description(description)
                .metadata(metadataJson)
                .build();

        auditLogRepository.save(entry);
    }
}
