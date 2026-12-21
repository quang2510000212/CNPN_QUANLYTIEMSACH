package vn.edu.hutech.thuvien.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.audit.entity.AuditLog;
import vn.edu.hutech.thuvien.audit.repository.AuditLogRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    AuditLogRepository auditLogs;

    @InjectMocks
    AuditLogService service;

    @Test
    @SuppressWarnings("unchecked")
    void searchSortsNewestFirstAndCapsPageSize() {
        AuditLog row = new AuditLog();
        row.setUsername("admin1");
        row.setCreatedAt(Instant.parse("2026-12-12T00:00:00Z"));
        when(auditLogs.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row)));

        var result = service.search("admin", "login", "2026-12-01", "2026-12-12T10:00:00Z", 0, 1000);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(auditLogs).findAll(any(Specification.class), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
        assertThat(pageable.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).username()).isEqualTo("admin1");
    }

    @Test
    void parseAcceptsDateAndInstantAndRejectsGarbage() {
        assertThat(AuditLogService.parse("2026-12-14T09:00:00Z", false)).isEqualTo(Instant.parse("2026-12-14T09:00:00Z"));
        assertThat(AuditLogService.parse("2026-12-14", true))
                .isAfter(AuditLogService.parse("2026-12-14", false));
        assertThat(AuditLogService.parse(" ", false)).isNull();
        assertThatThrownBy(() -> AuditLogService.parse("hom-qua", false)).isInstanceOf(BusinessException.class);
    }
}
