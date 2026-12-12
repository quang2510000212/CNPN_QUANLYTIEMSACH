package vn.edu.hutech.thuvien.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminException;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakEvent;
import vn.edu.hutech.thuvien.audit.entity.AuditLog;
import vn.edu.hutech.thuvien.audit.repository.AuditLogRepository;
import vn.edu.hutech.thuvien.audit.service.AuditEventCursorStore;
import vn.edu.hutech.thuvien.audit.service.KeycloakLoginEventJob;

@ExtendWith(MockitoExtension.class)
class KeycloakLoginEventJobTest {

    @Mock
    KeycloakAdminClient keycloak;

    @Mock
    AuditLogRepository auditLogs;

    @Mock
    AuditEventCursorStore cursorStore;

    @InjectMocks
    KeycloakLoginEventJob job;

    @Test
    @SuppressWarnings("unchecked")
    void savesOnlyEventsNewerThanCursorAndMovesCursor() {
        when(cursorStore.load()).thenReturn(Optional.of(1_000L));
        when(keycloak.listLoginEvents(Instant.ofEpochMilli(1_000L))).thenReturn(List.of(
                new KeycloakEvent(3_000L, "LOGIN_ERROR", "u2", "10.0.0.2", "invalid_user_credentials", Map.of("username", "an")),
                new KeycloakEvent(2_000L, "LOGIN", "u1", "10.0.0.1", null, Map.of("username", "binh")),
                new KeycloakEvent(1_000L, "LOGIN", "u0", "10.0.0.0", null, Map.of("username", "cu"))));

        job.pull();

        ArgumentCaptor<List<AuditLog>> saved = ArgumentCaptor.forClass(List.class);
        verify(auditLogs).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(AuditLog::getUsername).containsExactly("binh", "an");
        assertThat(saved.getValue().get(1).getAction()).isEqualTo("LOGIN_ERROR");
        assertThat(saved.getValue().get(1).getDetail()).isEqualTo("invalid_user_credentials");
        assertThat(saved.getValue().get(1).getIpAddress()).isEqualTo("10.0.0.2");
        assertThat(saved.getValue().get(0).getCreatedAt()).isEqualTo(Instant.ofEpochMilli(2_000L));
        verify(cursorStore).save(3_000L);
    }

    @Test
    void doesNothingWhenNoNewEvents() {
        when(cursorStore.load()).thenReturn(Optional.of(5_000L));
        when(keycloak.listLoginEvents(any())).thenReturn(List.of());

        job.pull();

        verify(auditLogs, never()).saveAll(any());
        verify(cursorStore, never()).save(anyLong());
    }

    @Test
    void keycloakDownIsSwallowed() {
        when(cursorStore.load()).thenReturn(Optional.of(5_000L));
        when(keycloak.listLoginEvents(any())).thenThrow(new KeycloakAdminException("down", null));

        job.pull(); // không ném ngoại lệ

        verify(cursorStore, never()).save(anyLong());
    }
}
