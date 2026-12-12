package vn.edu.hutech.thuvien.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@WebMvcTest(MeController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class MeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @Test
    void withoutTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meReturnsUserRolesAndPermissions() throws Exception {
        mockMvc.perform(get("/api/me")
                        .with(jwt()
                                .jwt(j -> j.subject("u-1")
                                        .claim("preferred_username", "docgia")
                                        .claim("email", "docgia@example.com")
                                        .claim("name", "Doc Gia"))
                                .authorities(new SimpleGrantedAuthority("ROLE_READER"),
                                        new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("u-1"))
                .andExpect(jsonPath("$.username").value("docgia"))
                .andExpect(jsonPath("$.email").value("docgia@example.com"))
                .andExpect(jsonPath("$.fullName").value("Doc Gia"))
                .andExpect(jsonPath("$.roles[0]").value("READER"))
                .andExpect(jsonPath("$.permissions[0]").value("BOOK_VIEW"));
    }

    @Test
    void permissionsEndpointReturnsArray() throws Exception {
        mockMvc.perform(get("/api/me/permissions")
                        .accept(MediaType.APPLICATION_JSON)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_READER"),
                                new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("BOOK_VIEW"));
    }
}
