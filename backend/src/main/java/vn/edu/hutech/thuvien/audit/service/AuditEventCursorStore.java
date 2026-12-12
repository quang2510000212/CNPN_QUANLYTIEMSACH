package vn.edu.hutech.thuvien.audit.service;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Lưu mốc thời gian sự kiện Keycloak đã kéo về lần cuối (bảng audit_event_cursor, một dòng). */
@Component
public class AuditEventCursorStore {

    private final JdbcTemplate jdbc;

    public AuditEventCursorStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> load() {
        List<Long> rows = jdbc.queryForList("SELECT last_event_time FROM audit_event_cursor WHERE id = 1", Long.class);
        return rows.stream().findFirst();
    }

    public void save(long lastEventTime) {
        jdbc.update("""
                INSERT INTO audit_event_cursor (id, last_event_time) VALUES (1, ?)
                ON CONFLICT (id) DO UPDATE SET last_event_time = EXCLUDED.last_event_time
                """, lastEventTime);
    }
}
