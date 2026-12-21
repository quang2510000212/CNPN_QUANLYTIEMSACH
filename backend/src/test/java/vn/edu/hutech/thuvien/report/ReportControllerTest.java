package vn.edu.hutech.thuvien.report;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.report.service.ReportFile;
import vn.edu.hutech.thuvien.report.service.ReportFormat;
import vn.edu.hutech.thuvien.report.service.ReportService;
import vn.edu.hutech.thuvien.report.web.ReportController;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(ReportController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class ReportControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    ReportService service;

    private static RequestPostProcessor staff() {
        return jwt().authorities(new SimpleGrantedAuthority("REPORT_VIEW"));
    }

    @Test
    void requiresReportView() throws Exception {
        mockMvc.perform(get("/api/reports/overdue").with(jwt().authorities(new SimpleGrantedAuthority("FINE_MANAGE"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void loansReportDownloadsPdf() throws Exception {
        when(service.loans(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7), ReportFormat.PDF))
                .thenReturn(new ReportFile("bao-cao-muon-tra-20261212.pdf", "application/pdf", new byte[] {'%'}));
        mockMvc.perform(get("/api/reports/loans").param("from", "2026-12-01").param("to", "2026-12-07")
                        .param("format", "pdf").with(staff()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition",
                        Matchers.containsString("bao-cao-muon-tra-20261212.pdf")));
    }

    @Test
    void invalidRangeReturns400() throws Exception {
        when(service.fines(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 1), ReportFormat.XLSX))
                .thenThrow(new BusinessException("Từ ngày không được sau đến ngày"));
        mockMvc.perform(get("/api/reports/fines").param("from", "2026-12-09").param("to", "2026-12-01")
                        .param("format", "xlsx").with(staff()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingDatesReturns400() throws Exception {
        mockMvc.perform(get("/api/reports/loans").with(staff())).andExpect(status().isBadRequest());
    }

    @Test
    void unknownFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/reports/overdue").param("format", "docx").with(staff()))
                .andExpect(status().isBadRequest());
    }
}
