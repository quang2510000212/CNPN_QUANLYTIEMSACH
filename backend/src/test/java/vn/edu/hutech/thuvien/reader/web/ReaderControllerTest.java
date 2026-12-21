package vn.edu.hutech.thuvien.reader.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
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

import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.service.ReaderManagementService;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(ReaderController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class ReaderControllerTest {

    private static final String BODY = "{\"fullName\":\"Nguyễn Văn A\",\"email\":\"a@example.com\","
            + "\"phone\":\"0901234567\",\"type\":\"STUDENT\",\"cardExpiry\":\"2027-12-31\"}";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    ReaderManagementService service;

    private static ReaderResponse reader() {
        return new ReaderResponse(7L, "DG000007", "Nguyễn Văn A", "a@example.com", "0901234567",
                ReaderType.STUDENT, LocalDate.of(2027, 12, 31), ReaderStatus.ACTIVE, null, 1, 2, Instant.now());
    }

    private static SimpleGrantedAuthority auth(String name) {
        return new SimpleGrantedAuthority(name);
    }

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/readers")).andExpect(status().isUnauthorized());
    }

    @Test
    void listWithoutReaderViewReturns403() throws Exception {
        mockMvc.perform(get("/api/readers").with(jwt().authorities(auth("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void listPassesFiltersAndReturnsPage() throws Exception {
        when(service.search(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResponse<>(List.of(reader()), 0, 20, 1, 1));

        mockMvc.perform(get("/api/readers").with(jwt().authorities(auth("READER_VIEW")))
                        .param("keyword", "DG0").param("type", "STUDENT").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].cardNumber").value("DG000007"))
                .andExpect(jsonPath("$.content[0].unpaidFines").value(2))
                .andExpect(jsonPath("$.totalElements").value(1));
        verify(service).search("DG0", ReaderType.STUDENT, ReaderStatus.ACTIVE, 0, 20);
    }

    @Test
    void listWithInvalidTypeReturns400() throws Exception {
        mockMvc.perform(get("/api/readers").with(jwt().authorities(auth("READER_VIEW"))).param("type", "ALIEN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getByIdReturnsReaderOr404() throws Exception {
        when(service.get(7L)).thenReturn(reader());
        when(service.get(9L)).thenThrow(new NotFoundException("Không tìm thấy độc giả"));
        mockMvc.perform(get("/api/readers/7").with(jwt().authorities(auth("READER_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
        mockMvc.perform(get("/api/readers/9").with(jwt().authorities(auth("READER_VIEW"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void postWithOnlyReaderViewReturns403() throws Exception {
        mockMvc.perform(post("/api/readers").with(jwt().authorities(auth("READER_VIEW")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verify(service, never()).create(any());
    }

    @Test
    void postCreatesAndReturns201() throws Exception {
        when(service.create(any())).thenReturn(reader());
        mockMvc.perform(post("/api/readers").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cardNumber").value("DG000007"));
    }

    @Test
    void postWithInvalidEmailAndMissingTypeReturns400() throws Exception {
        String body = "{\"fullName\":\"A\",\"email\":\"khong-phai-email\",\"cardExpiry\":\"2027-12-31\"}";
        mockMvc.perform(post("/api/readers").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
        verify(service, never()).create(any());
    }

    @Test
    void postDuplicateEmailReturns409() throws Exception {
        when(service.create(any())).thenThrow(new ConflictException("Email đã được dùng"));
        mockMvc.perform(post("/api/readers").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void putUpdatesReader() throws Exception {
        when(service.update(eq(7L), any())).thenReturn(reader());
        mockMvc.perform(put("/api/readers/7").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    void extendValidatesMonthsRange() throws Exception {
        when(service.extend(7L, 12)).thenReturn(reader());
        mockMvc.perform(put("/api/readers/7/extend").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"months\":12}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/readers/7/extend").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"months\":0}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/readers/7/extend").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"months\":49}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/readers/7/extend").with(jwt().authorities(auth("READER_VIEW")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"months\":12}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void lockRequiresLockedFlag() throws Exception {
        when(service.lock(7L, true)).thenReturn(reader());
        mockMvc.perform(put("/api/readers/7/lock").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"locked\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/readers/7/lock").with(jwt().authorities(auth("READER_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/readers/7/lock").with(jwt().authorities(auth("READER_VIEW")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"locked\":true}"))
                .andExpect(status().isForbidden());
    }
}
