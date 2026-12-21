package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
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

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.service.FineResponse;
import vn.edu.hutech.thuvien.loan.service.FineService;
import vn.edu.hutech.thuvien.loan.service.ReaderRef;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(FineController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class FineControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    FineService service;

    private static FineResponse fine(FineStatus status) {
        return new FineResponse(12L, new ReaderRef(7L, "Độc Giả", "DG000007"), 3L, "Clean Code", 30000,
                FineReason.OVERDUE, status, Instant.parse("2026-12-10T03:00:00Z"),
                status == FineStatus.PAID ? Instant.parse("2026-12-12T03:00:00Z") : null,
                status == FineStatus.PAID ? "u1" : null);
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor staff() {
        return jwt().jwt(j -> j.subject("u1")).authorities(new SimpleGrantedAuthority("FINE_MANAGE"));
    }

    @Test
    void listWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/fines").with(jwt().authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void listFiltersAndPages() throws Exception {
        when(service.search(FineStatus.UNPAID, 7L, 0, 20))
                .thenReturn(new PageResponse<>(List.of(fine(FineStatus.UNPAID)), 0, 20, 1, 1));
        mockMvc.perform(get("/api/fines").param("status", "UNPAID").param("readerId", "7").with(staff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].amount").value(30000))
                .andExpect(jsonPath("$.content[0].status").value("UNPAID"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void payReturnsPaidFine() throws Exception {
        when(service.pay(12L, "u1")).thenReturn(fine(FineStatus.PAID));
        mockMvc.perform(post("/api/fines/12/pay").with(staff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.collectedBy").value("u1"));
    }

    @Test
    void payAlreadyPaidReturns409() throws Exception {
        when(service.pay(12L, "u1")).thenThrow(new ConflictException("Khoản phạt này đã được thu tiền"));
        mockMvc.perform(post("/api/fines/12/pay").with(staff())).andExpect(status().isConflict());
    }

    @Test
    void payWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(post("/api/fines/12/pay")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void receiptReturnsPdfAttachment() throws Exception {
        byte[] pdf = "%PDF-1.5 test".getBytes(StandardCharsets.ISO_8859_1);
        when(service.receipt(12L)).thenReturn(new FineService.Receipt("bien-nhan-BN000012.pdf", pdf));
        mockMvc.perform(get("/api/fines/12/receipt").with(staff()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("bien-nhan-BN000012.pdf")))
                .andExpect(content().bytes(pdf));
    }

    @Test
    void receiptOfUnpaidFineReturns400() throws Exception {
        when(service.receipt(12L)).thenThrow(new BusinessException("Khoản phạt chưa được thu tiền"));
        mockMvc.perform(get("/api/fines/12/receipt").with(staff())).andExpect(status().isBadRequest());
    }

    @Test
    void receiptWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/fines/12/receipt")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isForbidden());
    }
}
