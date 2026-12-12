package vn.edu.hutech.thuvien.dashboard;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.dashboard.service.DashboardService;
import vn.edu.hutech.thuvien.dashboard.service.DashboardService.MonthCount;
import vn.edu.hutech.thuvien.dashboard.service.DashboardSummary;
import vn.edu.hutech.thuvien.dashboard.web.DashboardController;
import vn.edu.hutech.thuvien.loan.repository.BookLoanCount;
import vn.edu.hutech.thuvien.loan.repository.CategoryLoanCount;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(DashboardController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class DashboardControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    DashboardService service;

    private static RequestPostProcessor staff() {
        return jwt().authorities(new SimpleGrantedAuthority("REPORT_VIEW"));
    }

    @Test
    void withoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary").with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void summaryReturnsContractFields() throws Exception {
        when(service.summary()).thenReturn(new DashboardSummary(40, 120, 15, 4, 33, 85000));
        mockMvc.perform(get("/api/dashboard/summary").with(staff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTitles").value(40))
                .andExpect(jsonPath("$.unpaidFinesTotal").value(85000));
    }

    @Test
    void loansByMonthUsesDefaultOf12() throws Exception {
        when(service.loansByMonth(12)).thenReturn(List.of(new MonthCount("2026-12", 3)));
        mockMvc.perform(get("/api/dashboard/loans-by-month").with(staff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].month").value("2026-12"))
                .andExpect(jsonPath("$[0].count").value(3));
    }

    @Test
    void topBooksAndCategoryShare() throws Exception {
        when(service.topBooks(10)).thenReturn(List.of(new BookLoanCount(1L, "Clean Code", 9L)));
        when(service.categoryShare()).thenReturn(List.of(new CategoryLoanCount("Tin học", 20L)));
        mockMvc.perform(get("/api/dashboard/top-books").with(staff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookId").value(1))
                .andExpect(jsonPath("$[0].count").value(9));
        mockMvc.perform(get("/api/dashboard/category-share").with(staff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Tin học"));
    }
}
