package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.service.FineResponse;
import vn.edu.hutech.thuvien.loan.service.MyLoanResponse;
import vn.edu.hutech.thuvien.loan.service.MyLoanService;
import vn.edu.hutech.thuvien.loan.service.MyLoanStatus;
import vn.edu.hutech.thuvien.loan.service.ReaderRef;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.service.ReaderService;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(MyLoanController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class MyLoanControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    ReaderService readerService;

    @MockitoBean
    MyLoanService myLoanService;

    private static Reader reader(long id) {
        Reader r = new Reader();
        r.setId(id);
        return r;
    }

    private static MyLoanResponse loan() {
        return new MyLoanResponse(1L, 101L, new MyLoanResponse.BookInfo(5L, "Clean Code", null), "BC1",
                Instant.parse("2026-11-28T01:00:00Z"), LocalDate.of(2026, 12, 15), null, 3, false, 0, true);
    }

    @Test
    void loansWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/me/loans")).andExpect(status().isUnauthorized());
    }

    @Test
    void loansWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/me/loans")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void loansReturnsMyLoansForStatus() throws Exception {
        when(readerService.requireByKeycloakId("u-1")).thenReturn(reader(7L));
        when(myLoanService.loans(7L, MyLoanStatus.ACTIVE)).thenReturn(List.of(loan()));

        mockMvc.perform(get("/api/me/loans").param("status", "ACTIVE")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].loanItemId").value(1))
                .andExpect(jsonPath("$[0].book.title").value("Clean Code"))
                .andExpect(jsonPath("$[0].copyBarcode").value("BC1"))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-15"))
                .andExpect(jsonPath("$[0].daysLeft").value(3))
                .andExpect(jsonPath("$[0].overdue").value(false))
                .andExpect(jsonPath("$[0].canRenew").value(true));
    }

    @Test
    void loansWithoutStatusPassesNull() throws Exception {
        when(readerService.requireByKeycloakId("u-1")).thenReturn(reader(7L));
        when(myLoanService.loans(7L, null)).thenReturn(List.of());

        mockMvc.perform(get("/api/me/loans")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        verify(myLoanService).loans(7L, null);
    }

    @Test
    void loansWithInvalidStatusReturns400() throws Exception {
        mockMvc.perform(get("/api/me/loans").param("status", "LOST")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loansWithoutReaderProfileReturns404() throws Exception {
        when(readerService.requireByKeycloakId("u-9"))
                .thenThrow(new NotFoundException("Tài khoản này không có hồ sơ độc giả"));
        mockMvc.perform(get("/api/me/loans")
                        .with(jwt().jwt(j -> j.subject("u-9"))
                                .authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void finesReturnsMyFines() throws Exception {
        when(readerService.requireByKeycloakId("u-1")).thenReturn(reader(7L));
        when(myLoanService.fines(7L)).thenReturn(List.of(new FineResponse(1L, new ReaderRef(7L, "Độc Giả", "DG000007"),
                3L, "Clean Code", 25000, FineReason.OVERDUE, FineStatus.UNPAID,
                Instant.parse("2026-12-01T02:00:00Z"), null, null)));

        mockMvc.perform(get("/api/me/fines")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(25000))
                .andExpect(jsonPath("$[0].reason").value("OVERDUE"))
                .andExpect(jsonPath("$[0].status").value("UNPAID"))
                .andExpect(jsonPath("$[0].bookTitle").value("Clean Code"))
                .andExpect(jsonPath("$[0].reader.cardNumber").value("DG000007"));
    }

    @Test
    void finesWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/me/fines")
                        .with(jwt().authorities(new SimpleGrantedAuthority("FINE_MANAGE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void finesWithoutReaderProfileReturns404() throws Exception {
        when(readerService.requireByKeycloakId("u-9"))
                .thenThrow(new NotFoundException("Tài khoản này không có hồ sơ độc giả"));
        mockMvc.perform(get("/api/me/fines")
                        .with(jwt().jwt(j -> j.subject("u-9"))
                                .authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void renewReturnsUpdatedLoan() throws Exception {
        when(readerService.requireByKeycloakId("u-1")).thenReturn(reader(7L));
        when(myLoanService.renew(1L, 7L)).thenReturn(loan());

        mockMvc.perform(post("/api/me/loans/1/renew")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_RENEW_OWN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanItemId").value(1))
                .andExpect(jsonPath("$.dueDate").value("2026-12-15"));
    }

    @Test
    void renewWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(post("/api/me/loans/1/renew")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void renewRuleViolationReturns400WithReason() throws Exception {
        when(readerService.requireByKeycloakId("u-1")).thenReturn(reader(7L));
        when(myLoanService.renew(1L, 7L)).thenThrow(new BusinessException("Sách đã quá hạn, không thể gia hạn"));

        mockMvc.perform(post("/api/me/loans/1/renew")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_RENEW_OWN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sách đã quá hạn, không thể gia hạn"));
    }

    @Test
    void renewNotMineReturns404() throws Exception {
        when(readerService.requireByKeycloakId("u-1")).thenReturn(reader(7L));
        when(myLoanService.renew(9L, 7L)).thenThrow(new NotFoundException("Không tìm thấy lượt mượn"));

        mockMvc.perform(post("/api/me/loans/9/renew")
                        .with(jwt().jwt(j -> j.subject("u-1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_RENEW_OWN"))))
                .andExpect(status().isNotFound());
    }
}
