package vn.edu.hutech.thuvien.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import vn.edu.hutech.thuvien.audit.entity.AuditLog;
import vn.edu.hutech.thuvien.audit.repository.AuditLogRepository;

class AuditAspectTest {

    public record Item(Long id, String name) {
    }

    public static class Target {

        @Audited(action = "CREATE", entityType = "ITEM")
        public Item create(String name, String secret) {
            return new Item(42L, name);
        }

        @Audited(action = "DELETE", entityType = "ITEM")
        public void delete(Long id) {
        }

        @Audited(action = "UPDATE", entityType = "ITEM")
        public Item fail(Long id) {
            throw new IllegalStateException("boom");
        }
    }

    private AuditLogRepository repository;
    private Target proxy;

    @BeforeEach
    void setUp() {
        repository = mock(AuditLogRepository.class);
        AspectJProxyFactory factory = new AspectJProxyFactory(new Target());
        factory.addAspect(new AuditAspect(repository));
        proxy = factory.getProxy();

        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("admin1", "n/a", "ROLE_ADMIN"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.5");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    private AuditLog saved() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void recordsUserIpActionAndIdFromResult() {
        proxy.create("Sách mới", "mat-khau-bi-mat");

        AuditLog log = saved();
        assertThat(log.getUsername()).isEqualTo("admin1");
        assertThat(log.getIpAddress()).isEqualTo("10.0.0.5");
        assertThat(log.getAction()).isEqualTo("CREATE");
        assertThat(log.getEntityType()).isEqualTo("ITEM");
        assertThat(log.getEntityId()).isEqualTo("42");
        assertThat(log.getDetail()).contains("name=Sách mới").doesNotContain("mat-khau-bi-mat");
    }

    @Test
    void usesIdArgumentWhenMethodReturnsNothing() {
        proxy.delete(7L);

        AuditLog log = saved();
        assertThat(log.getEntityId()).isEqualTo("7");
        assertThat(log.getDetail()).isEqualTo("delete(id=7)");
    }

    @Test
    void prefersForwardedForHeaderAndFallsBackToSystemUser() {
        SecurityContextHolder.clearContext();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        proxy.delete(1L);

        AuditLog log = saved();
        assertThat(log.getUsername()).isEqualTo("system");
        assertThat(log.getIpAddress()).isEqualTo("203.0.113.9");
    }

    @Test
    void doesNotRecordWhenMethodFails() {
        assertThatThrownBy(() -> proxy.fail(1L)).isInstanceOf(IllegalStateException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void auditFailureDoesNotBreakBusinessMethod() {
        when(repository.save(any())).thenThrow(new IllegalStateException("db down"));

        Item item = proxy.create("A", "b");

        assertThat(item.id()).isEqualTo(42L);
    }
}
