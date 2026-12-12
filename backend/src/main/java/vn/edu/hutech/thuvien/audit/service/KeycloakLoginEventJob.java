package vn.edu.hutech.thuvien.audit.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakEvent;
import vn.edu.hutech.thuvien.audit.entity.AuditLog;
import vn.edu.hutech.thuvien.audit.repository.AuditLogRepository;

/**
 * Cứ 5 phút kéo sự kiện LOGIN / LOGIN_ERROR từ Keycloak về audit_logs. Mốc thời gian sự kiện cuối được lưu
 * trong audit_event_cursor để không ghi trùng; lỗi kết nối Keycloak chỉ log cảnh báo và thử lại ở lượt sau.
 */
@Component
public class KeycloakLoginEventJob {

    private static final Logger log = LoggerFactory.getLogger(KeycloakLoginEventJob.class);

    private final KeycloakAdminClient keycloak;
    private final AuditLogRepository auditLogs;
    private final AuditEventCursorStore cursorStore;

    public KeycloakLoginEventJob(KeycloakAdminClient keycloak, AuditLogRepository auditLogs,
                                 AuditEventCursorStore cursorStore) {
        this.keycloak = keycloak;
        this.auditLogs = auditLogs;
        this.cursorStore = cursorStore;
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void pull() {
        try {
            int saved = importNewEvents();
            if (saved > 0) {
                log.info("Đã ghi {} sự kiện đăng nhập từ Keycloak vào nhật ký", saved);
            }
        } catch (RuntimeException e) {
            log.warn("Không kéo được sự kiện đăng nhập từ Keycloak: {}", e.getMessage());
        }
    }

    /** Trả về số sự kiện mới đã ghi. */
    int importNewEvents() {
        long cursor = cursorStore.load().orElseGet(() -> Instant.now().minus(1, ChronoUnit.DAYS).toEpochMilli());
        List<KeycloakEvent> events = keycloak.listLoginEvents(Instant.ofEpochMilli(cursor)).stream()
                .filter(e -> e.time() != null && e.time() > cursor)
                .sorted(Comparator.comparing(KeycloakEvent::time))
                .toList();
        if (events.isEmpty()) {
            return 0;
        }
        auditLogs.saveAll(events.stream().map(KeycloakLoginEventJob::toAuditLog).toList());
        cursorStore.save(events.get(events.size() - 1).time());
        return events.size();
    }

    private static AuditLog toAuditLog(KeycloakEvent event) {
        String username = event.details() == null ? null : event.details().get("username");
        AuditLog entry = new AuditLog();
        entry.setUsername(username != null ? username : event.userId() != null ? event.userId() : "unknown");
        entry.setAction(event.type());
        entry.setEntityType("USER");
        entry.setEntityId(event.userId());
        entry.setDetail(event.error());
        entry.setIpAddress(event.ipAddress());
        entry.setCreatedAt(Instant.ofEpochMilli(event.time()));
        return entry;
    }
}
