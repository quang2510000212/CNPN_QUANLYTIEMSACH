package vn.edu.hutech.thuvien.audit.web;

import java.time.Instant;

import vn.edu.hutech.thuvien.audit.entity.AuditLog;

public record AuditLogResponse(
        Long id,
        String username,
        String action,
        String entityType,
        String entityId,
        String detail,
        String ipAddress,
        Instant createdAt) {

    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getUsername(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getDetail(), log.getIpAddress(), log.getCreatedAt());
    }
}
