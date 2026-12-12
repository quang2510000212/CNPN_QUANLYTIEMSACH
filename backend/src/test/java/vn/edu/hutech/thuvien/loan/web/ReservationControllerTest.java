package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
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
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.service.BookRef;
import vn.edu.hutech.thuvien.loan.service.ReaderRef;
import vn.edu.hutech.thuvien.loan.service.ReservationResponse;
import vn.edu.hutech.thuvien.loan.service.ReservationService;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.service.ReaderService;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(ReservationController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class ReservationControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    ReaderService readerService;
    @MockitoBean
    ReservationService service;

    private static ReservationResponse waiting() {
        return new ReservationResponse(5L, new BookRef(10L, "Clean Code"), new ReaderRef(7L, "Độc Giả", "DG000007"),
                ReservationStatus.WAITING, 2, Instant.parse("2026-12-12T03:00:00Z"), null);
    }

    private void givenReader() {
        Reader r = new Reader();
        r.setId(7L);
        when(readerService.requireByKeycloakId("u-1")).thenReturn(r);
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor reader() {
        return jwt().jwt(j -> j.subject("u-1")).authorities(new SimpleGrantedAuthority("RESERVATION_OWN"));
    }

    @Test
    void mineWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/me/reservations").with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void mineReturnsReservations() throws Exception {
        givenReader();
        when(service.listMine(7L)).thenReturn(List.of(waiting()));
        mockMvc.perform(get("/api/me/reservations").with(reader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("WAITING"))
                .andExpect(jsonPath("$[0].queuePosition").value(2))
                .andExpect(jsonPath("$[0].book.title").value("Clean Code"));
    }

    @Test
    void createReturns201() throws Exception {
        givenReader();
        when(service.create(7L, 10L)).thenReturn(waiting());
        mockMvc.perform(post("/api/me/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":10}").with(reader()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void createRuleViolationReturns400() throws Exception {
        givenReader();
        when(service.create(7L, 10L)).thenThrow(new BusinessException("Bạn đã đặt trước sách này"));
        mockMvc.perform(post("/api/me/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":10}").with(reader()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Bạn đã đặt trước sách này"));
    }

    @Test
    void createWithoutBookIdReturns400() throws Exception {
        mockMvc.perform(post("/api/me/reservations").contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(reader()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void cancelReturns204() throws Exception {
        givenReader();
        mockMvc.perform(delete("/api/me/reservations/5").with(reader())).andExpect(status().isNoContent());
        verify(service).cancel(5L, 7L);
    }

    @Test
    void cancelNotMineReturns404() throws Exception {
        givenReader();
        org.mockito.Mockito.doThrow(new NotFoundException("Không tìm thấy đặt trước")).when(service).cancel(5L, 7L);
        mockMvc.perform(delete("/api/me/reservations/5").with(reader())).andExpect(status().isNotFound());
    }

    @Test
    void staffListRequiresLoanCreate() throws Exception {
        mockMvc.perform(get("/api/reservations").with(reader())).andExpect(status().isForbidden());
    }

    @Test
    void staffListFiltersByStatus() throws Exception {
        when(service.search(ReservationStatus.WAITING, 0, 20))
                .thenReturn(new PageResponse<>(List.of(waiting()), 0, 20, 1, 1));
        mockMvc.perform(get("/api/reservations").param("status", "WAITING")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
