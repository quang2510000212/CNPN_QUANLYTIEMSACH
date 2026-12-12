package vn.edu.hutech.thuvien.audit;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.audit.service.AuditLogService;
import vn.edu.hutech.thuvien.audit.web.AuditLogController;
import vn.edu.hutech.thuvien.audit.web.AuditLogResponse;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(AuditLogController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class AuditLogControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    AuditLogService service;

    @Test
    void withoutAuditViewReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/audit-logs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER_MANAGE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void searchReturnsPage() throws Exception {
        AuditLogResponse row = new AuditLogResponse(1L, "admin1", "LOGIN", "USER", "u1", null, "10.0.0.1",
                Instant.parse("2026-12-12T01:00:00Z"));
        when(service.search("admin", "LOGIN", "2026-12-01", null, 0, 20))
                .thenReturn(new PageResponse<>(List.of(row), 0, 20, 1, 1));

        mockMvc.perform(get("/api/admin/audit-logs?username=admin&action=LOGIN&from=2026-12-01")
                        .with(jwt().authorities(new SimpleGrantedAuthority("AUDIT_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("admin1"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
