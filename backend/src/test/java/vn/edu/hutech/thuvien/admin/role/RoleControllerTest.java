package vn.edu.hutech.thuvien.admin.role;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(RoleController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class RoleControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    RoleService roleService;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/roles")).andExpect(status().isUnauthorized());
    }

    @Test
    void withoutRoleManageReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"),
                                new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void listReturnsRoles() throws Exception {
        when(roleService.list()).thenReturn(List.of(new RoleResponse("ADMIN", "Quản trị", true)));
        mockMvc.perform(get("/api/admin/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("ADMIN"))
                .andExpect(jsonPath("$[0].system").value(true));
    }

    @Test
    void userManageCanListButNotCreateOrDelete() throws Exception {
        when(roleService.list()).thenReturn(List.of());
        mockMvc.perform(get("/api/admin/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER_MANAGE"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"THU_KHO\",\"description\":\"x\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/roles/THU_KHO")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER_MANAGE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createWithInvalidNameReturns400() throws Exception {
        mockMvc.perform(post("/api/admin/roles")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"thu kho\",\"description\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/roles/THU_KHO")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE"))))
                .andExpect(status().isNoContent());
        verify(roleService).delete("THU_KHO");
    }
}
