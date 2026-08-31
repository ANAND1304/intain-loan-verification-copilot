package com.intain.loanverify.dto.audit;

import com.intain.loanverify.entity.AuditLog;

import java.time.OffsetDateTime;

public record AuditLogDto(
        Long id,
        String eventType,
        String loanId,
        String entityType,
        Long entityId,
        String actorEmail,
        String actorRole,
        String description,
        String metadata,
        OffsetDateTime createdAt
) {
    public static AuditLogDto from(AuditLog a) {
        return new AuditLogDto(
                a.getId(), a.getEventType(), a.getLoanRef() != null ? a.getLoanRef().getLoanId() : null,
                a.getEntityType(), a.getEntityId(), a.getActor() != null ? a.getActor().getEmail() : null,
                a.getActorRole(), a.getDescription(), a.getMetadata(), a.getCreatedAt()
        );
    }
}
