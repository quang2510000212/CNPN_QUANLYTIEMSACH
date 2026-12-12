package vn.edu.hutech.thuvien.loan.web;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.common.excel.ExcelFile;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.loan.service.LoanExportService;
import vn.edu.hutech.thuvien.loan.service.MyLoanStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.service.ReaderExportService;
import vn.edu.hutech.thuvien.reader.web.ReaderExportController;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest({LoanExportController.class, ReaderExportController.class})
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class ExportControllersTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    LoanExportService loanExport;
    @MockitoBean
    ReaderExportService readerExport;

    @Test
    void loanExportNeedsReportViewAndReturnsXlsx() throws Exception {
        mockMvc.perform(get("/api/loans/export").with(jwt().authorities(new SimpleGrantedAuthority("LOAN_CREATE"))))
                .andExpect(status().isForbidden());

        when(loanExport.export(7L, MyLoanStatus.ACTIVE, true))
                .thenReturn(new ExcelFile("phieu-muon-20261212.xlsx", new byte[] {1}));
        mockMvc.perform(get("/api/loans/export").param("readerId", "7").param("status", "ACTIVE")
                        .param("overdue", "true")
                        .with(jwt().authorities(new SimpleGrantedAuthority("REPORT_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition", Matchers.containsString("phieu-muon-20261212.xlsx")));
    }

    @Test
    void readerExportNeedsReaderView() throws Exception {
        mockMvc.perform(get("/api/readers/export").with(jwt().authorities(new SimpleGrantedAuthority("REPORT_VIEW"))))
                .andExpect(status().isForbidden());

        when(readerExport.export("an", ReaderType.STUDENT, ReaderStatus.ACTIVE))
                .thenReturn(new ExcelFile("doc-gia-20261212.xlsx", new byte[] {1}));
        mockMvc.perform(get("/api/readers/export").param("keyword", "an").param("type", "STUDENT")
                        .param("status", "ACTIVE")
                        .with(jwt().authorities(new SimpleGrantedAuthority("READER_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", Matchers.containsString("doc-gia-20261212.xlsx")));
    }
}
