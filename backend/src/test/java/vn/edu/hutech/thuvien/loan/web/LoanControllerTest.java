package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.loan.service.BookRef;
import vn.edu.hutech.thuvien.loan.service.LoanItemResponse;
import vn.edu.hutech.thuvien.loan.service.LoanResponse;
import vn.edu.hutech.thuvien.loan.service.LoanService;
import vn.edu.hutech.thuvien.loan.service.MyLoanStatus;
import vn.edu.hutech.thuvien.loan.service.ReaderRef;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(LoanController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class LoanControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    LoanService service;

    private static LoanResponse loan() {
        return new LoanResponse(5L, new ReaderRef(7L, "Độc Giả", "DG000007"),
                List.of(new LoanItemResponse(1L, 3L, "BC1", new BookRef(9L, "Clean Code"),
                        LocalDate.of(2026, 12, 26), null, null, 0)),
                Instant.parse("2026-12-12T03:00:00Z"), "thuthu");
    }

    @Test
    void createWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"readerId\":7,\"barcodes\":[\"BC1\"]}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_RETURN"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void createReturns201() throws Exception {
        when(service.create(eq("u1"), eq(7L), eq(List.of("BC1")))).thenReturn(loan());
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"readerId\":7,\"barcodes\":[\"BC1\"]}")
                        .with(jwt().jwt(j -> j.subject("u1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.items[0].copyBarcode").value("BC1"))
                .andExpect(jsonPath("$.items[0].book.title").value("Clean Code"));
    }

    @Test
    void createWithEmptyBarcodesReturns400() throws Exception {
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"readerId\":7,\"barcodes\":[]}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void createBusinessRuleViolationReturns400() throws Exception {
        when(service.create(eq("u1"), eq(7L), eq(List.of("BC1"))))
                .thenThrow(new BusinessException("Thẻ thư viện đã hết hạn"));
        mockMvc.perform(post("/api/loans").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"readerId\":7,\"barcodes\":[\"BC1\"]}")
                        .with(jwt().jwt(j -> j.subject("u1"))
                                .authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thẻ thư viện đã hết hạn"));
    }

    @Test
    void listPassesFilters() throws Exception {
        when(service.search(7L, MyLoanStatus.ACTIVE, true, 0, 20))
                .thenReturn(new PageResponse<>(List.of(loan()), 0, 20, 1, 1));
        mockMvc.perform(get("/api/loans").param("readerId", "7").param("status", "ACTIVE").param("overdue", "true")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getByIdReturnsLoan() throws Exception {
        when(service.get(5L)).thenReturn(loan());
        mockMvc.perform(get("/api/loans/5").with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reader.cardNumber").value("DG000007"));
    }

    @Test
    void checkWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/loans/check").param("cardNumber", "DG000007")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }
}
