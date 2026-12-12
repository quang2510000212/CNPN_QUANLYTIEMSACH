package vn.edu.hutech.thuvien.admin.permission;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(PermissionAdminController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class PermissionAdminControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    PermissionMatrixService service;

    @Test
    void matrixWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/role-permissions")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void replaceReturnsRoleAndPermissions() throws Exception {
        when(service.replace("LIBRARIAN", List.of("BOOK_VIEW")))
                .thenReturn(new RolePermissionResult("LIBRARIAN", List.of("BOOK_VIEW")));
        mockMvc.perform(put("/api/admin/role-permissions/LIBRARIAN")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"BOOK_VIEW\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LIBRARIAN"))
                .andExpect(jsonPath("$.permissions[0]").value("BOOK_VIEW"));
    }

    @Test
    void replaceBusinessErrorReturns400() throws Exception {
        when(service.replace("ADMIN", List.of("BOOK_VIEW")))
                .thenThrow(new BusinessException("Không được bỏ quyền ROLE_MANAGE khỏi vai trò ADMIN"));
        mockMvc.perform(put("/api/admin/role-permissions/ADMIN")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"BOOK_VIEW\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replaceWithoutBodyListReturns400() throws Exception {
        mockMvc.perform(put("/api/admin/role-permissions/ADMIN")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
