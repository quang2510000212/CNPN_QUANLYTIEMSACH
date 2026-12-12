package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.ArgumentMatchers.any;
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

import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.ItemCondition;
import vn.edu.hutech.thuvien.loan.service.BookRef;
import vn.edu.hutech.thuvien.loan.service.FineResponse;
import vn.edu.hutech.thuvien.loan.service.LoanItemResponse;
import vn.edu.hutech.thuvien.loan.service.ReaderRef;
import vn.edu.hutech.thuvien.loan.service.ReturnLookupResponse;
import vn.edu.hutech.thuvien.loan.service.ReturnResponse;
import vn.edu.hutech.thuvien.loan.service.ReturnService;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(ReturnController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class ReturnControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    ReturnService service;

    @Test
    void lookupWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/loan-items/by-barcode/BC1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void lookupUnknownBarcodeReturns404() throws Exception {
        when(service.lookup("BC1")).thenThrow(new NotFoundException("Không có lượt mượn đang mở"));
        mockMvc.perform(get("/api/loan-items/by-barcode/BC1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_RETURN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void lookupReturnsEstimate() throws Exception {
        LoanItemResponse item = new LoanItemResponse(1L, 3L, "BC1", new BookRef(9L, "Clean Code"),
                LocalDate.of(2026, 12, 9), null, null, 0);
        when(service.lookup("BC1")).thenReturn(new ReturnLookupResponse(item, null,
                new ReaderRef(7L, "Độc Giả", "DG000007"), 3, 15000));
        mockMvc.perform(get("/api/loan-items/by-barcode/BC1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_RETURN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdueDays").value(3))
                .andExpect(jsonPath("$.estimatedFine").value(15000))
                .andExpect(jsonPath("$.loanItem.copyBarcode").value("BC1"));
    }

    @Test
    void returnWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(post("/api/loans/return").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"loanItemId\":1,\"condition\":\"GOOD\"}]}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void returnWithEmptyItemsReturns400() throws Exception {
        mockMvc.perform(post("/api/loans/return").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_RETURN"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void returnWithInvalidConditionReturns400() throws Exception {
        mockMvc.perform(post("/api/loans/return").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"loanItemId\":1,\"condition\":\"BROKEN\"}]}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_RETURN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnReturnsItemsAndFines() throws Exception {
        LoanItemResponse item = new LoanItemResponse(1L, 3L, "BC1", new BookRef(9L, "Clean Code"),
                LocalDate.of(2026, 12, 9), Instant.parse("2026-12-12T03:00:00Z"), ItemCondition.DAMAGED, 0);
        FineResponse fine = new FineResponse(4L, new ReaderRef(7L, "Độc Giả", "DG000007"), 1L, "Clean Code",
                50000, FineReason.DAMAGED, FineStatus.UNPAID, Instant.parse("2026-12-12T03:00:00Z"), null, null);
        when(service.returnItems(any())).thenReturn(new ReturnResponse(List.of(item), List.of(fine)));

        mockMvc.perform(post("/api/loans/return").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"loanItemId\":1,\"condition\":\"DAMAGED\"}]}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_RETURN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returned[0].condition").value("DAMAGED"))
                .andExpect(jsonPath("$.fines[0].amount").value(50000))
                .andExpect(jsonPath("$.fines[0].reason").value("DAMAGED"));
    }
}
