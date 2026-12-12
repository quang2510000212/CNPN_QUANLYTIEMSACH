-- Mốc thời gian (epoch mili giây) của sự kiện đăng nhập Keycloak đã kéo về audit_logs lần cuối.
-- Luôn chỉ có một dòng (id = 1) để job không ghi trùng sự kiện.
CREATE TABLE audit_event_cursor (
    id              SMALLINT PRIMARY KEY CHECK (id = 1),
    last_event_time BIGINT NOT NULL
);
