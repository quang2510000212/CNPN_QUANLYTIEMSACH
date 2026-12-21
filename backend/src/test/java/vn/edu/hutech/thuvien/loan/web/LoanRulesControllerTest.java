package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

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
import vn.edu.hutech.thuvien.loan.service.LoanRulesResponse;
import vn.edu.hutech.thuvien.loan.service.LoanRulesService;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(LoanRulesController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class LoanRulesControllerTest {

    private static final String VALID = """
            {"loanDays":14,"maxBooksStudent":5,"maxBooksLecturer":10,"finePerDay":5000,
             "damageFineRate":0.5,"lostFineRate":1.0,"holdDays":3,"maxRenewals":1}""";

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    LoanRulesService service;

    private static LoanRulesResponse response() {
        return new LoanRulesResponse(14, 5, 10, 5000, new BigDecimal("0.50"), new BigDecimal("1.00"), 3, 1);
    }

    @Test
    void getWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/loan-rules")).andExpect(status().isUnauthorized());
    }

    @Test
    void getReturnsRulesForAnyAuthenticatedUser() throws Exception {
        when(service.get()).thenReturn(response());
        mockMvc.perform(get("/api/loan-rules").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loanDays").value(14))
                .andExpect(jsonPath("$.finePerDay").value(5000))
                .andExpect(jsonPath("$.damageFineRate").value(0.5));
    }

    @Test
    void putWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(put("/api/loan-rules").contentType(MediaType.APPLICATION_JSON).content(VALID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER_MANAGE"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void putUpdatesRules() throws Exception {
        when(service.update(any(LoanRulesRequest.class))).thenReturn(response());
        mockMvc.perform(put("/api/loan-rules").contentType(MediaType.APPLICATION_JSON).content(VALID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxBooksLecturer").value(10));
    }

    @Test
    void putWithInvalidValuesReturns400() throws Exception {
        String invalid = """
                {"loanDays":0,"maxBooksStudent":5,"maxBooksLecturer":10,"finePerDay":5000,
                 "damageFineRate":6,"lostFineRate":1.0,"holdDays":3,"maxRenewals":1}""";
        mockMvc.perform(put("/api/loan-rules").contentType(MediaType.APPLICATION_JSON).content(invalid)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MANAGE"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
        verifyNoInteractions(service);
    }
}
