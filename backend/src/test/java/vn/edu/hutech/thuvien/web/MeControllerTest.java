package vn.edu.hutech.thuvien.web;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.service.ReaderService;
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;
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

    @MockitoBean
    ReaderService readerService;

    private static Reader readerWithId(long id) {
        Reader r = new Reader();
        r.setId(id);
        return r;
    }

    private static ReaderResponse readerResponse() {
        return new ReaderResponse(7L, "DG000007", "Doc Gia", "docgia@example.com", "0900000000",
                ReaderType.STUDENT, LocalDate.parse("2027-12-12"), ReaderStatus.ACTIVE, "u-1",
                1L, 0L, Instant.parse("2026-12-12T00:00:00Z"));
    }

    @Test
    void withoutTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meReturnsUserRolesPermissionsAndReaderId() throws Exception {
        when(readerService.syncReader("u-1", "docgia@example.com", "Doc Gia", "docgia"))
                .thenReturn(readerWithId(7L));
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
                .andExpect(jsonPath("$.permissions[0]").value("BOOK_VIEW"))
                .andExpect(jsonPath("$.readerId").value(7));
    }

    @Test
    void meHasNullReaderIdForNonReader() throws Exception {
        mockMvc.perform(get("/api/me")
                        .with(jwt().jwt(j -> j.subject("u-2").claim("preferred_username", "thuthu1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"),
                                        new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readerId").value(nullValue()));
        verify(readerService, org.mockito.Mockito.never()).syncReader(any(), any(), any(), any());
    }

    @Test
    void profileReturnsReaderForReaderRole() throws Exception {
        when(readerService.syncReader("u-1", "docgia@example.com", "Doc Gia", "docgia"))
                .thenReturn(readerWithId(7L));
        when(readerService.toResponse(any(Reader.class))).thenReturn(readerResponse());
        mockMvc.perform(get("/api/me/profile")
                        .with(jwt()
                                .jwt(j -> j.subject("u-1")
                                        .claim("preferred_username", "docgia")
                                        .claim("email", "docgia@example.com")
                                        .claim("name", "Doc Gia"))
                                .authorities(new SimpleGrantedAuthority("ROLE_READER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.cardNumber").value("DG000007"))
                .andExpect(jsonPath("$.type").value("STUDENT"))
                .andExpect(jsonPath("$.activeLoans").value(1))
                .andExpect(jsonPath("$.unpaidFines").value(0));
    }

    @Test
    void profileReturns404ForNonReader() throws Exception {
        when(readerService.requireByKeycloakId("u-2"))
                .thenThrow(new NotFoundException("Tài khoản này không có hồ sơ độc giả"));
        mockMvc.perform(get("/api/me/profile")
                        .with(jwt().jwt(j -> j.subject("u-2"))
                                .authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateProfileDelegatesToService() throws Exception {
        when(readerService.syncReader("u-1", null, null, "docgia")).thenReturn(readerWithId(7L));
        when(readerService.updateProfile(7L, "Doc Gia", "0900000000")).thenReturn(readerResponse());
        mockMvc.perform(put("/api/me/profile")
                        .with(jwt()
                                .jwt(j -> j.subject("u-1").claim("preferred_username", "docgia"))
                                .authorities(new SimpleGrantedAuthority("ROLE_READER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Doc Gia\",\"phone\":\"0900000000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Doc Gia"));
    }

    @Test
    void updateProfileRejectsBlankName() throws Exception {
        mockMvc.perform(put("/api/me/profile")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_READER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" \",\"phone\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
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

    @Test
    void roleManagePermissionIsNotTreatedAsRole() throws Exception {
        mockMvc.perform(get("/api/me/permissions")
                        .with(jwt()
                                .jwt(j -> j.subject("u-9")
                                        .claim("realm_access", java.util.Map.of("roles", java.util.List.of("ADMIN"))))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"),
                                        new SimpleGrantedAuthority("ROLE_MANAGE"),
                                        new SimpleGrantedAuthority("USER_MANAGE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("ROLE_MANAGE"))
                .andExpect(jsonPath("$[1]").value("USER_MANAGE"));
    }
}
