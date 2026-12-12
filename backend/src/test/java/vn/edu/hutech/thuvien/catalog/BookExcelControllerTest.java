package vn.edu.hutech.thuvien.catalog;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hutech.thuvien.catalog.service.BookExportService;
import vn.edu.hutech.thuvien.catalog.service.BookImportResult;
import vn.edu.hutech.thuvien.catalog.service.BookImportService;
import vn.edu.hutech.thuvien.catalog.service.BookSearchCriteria;
import vn.edu.hutech.thuvien.catalog.web.BookExcelController;
import vn.edu.hutech.thuvien.common.excel.ExcelFile;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(BookExcelController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class BookExcelControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    BookImportService importService;
    @MockitoBean
    BookExportService exportService;

    private static RequestPostProcessor importer() {
        return jwt().authorities(new SimpleGrantedAuthority("BOOK_IMPORT"));
    }

    private static MockMultipartFile xlsx() {
        return new MockMultipartFile("file", "sach.xlsx", "application/octet-stream", new byte[] {1, 2, 3});
    }

    @Test
    void templateRequiresPermission() throws Exception {
        mockMvc.perform(get("/api/books/import/template")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(importService);
    }

    @Test
    void templateDownloadsXlsx() throws Exception {
        when(importService.template()).thenReturn(new byte[] {1, 2});
        mockMvc.perform(get("/api/books/import/template").with(importer()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("mau-nhap-sach.xlsx")));
    }

    @Test
    void importReturnsResult() throws Exception {
        when(importService.importBooks(any(), eq(true))).thenReturn(new BookImportResult(3, 1,
                List.of(new BookImportResult.RowError(4, "ISBN không hợp lệ"))));
        mockMvc.perform(multipart("/api/books/import").file(xlsx()).param("skipErrors", "true").with(importer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(3))
                .andExpect(jsonPath("$.skipped").value(1))
                .andExpect(jsonPath("$.errors[0].row").value(4));
    }

    @Test
    void importWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(multipart("/api/books/import").file(xlsx())
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(importService);
    }

    @Test
    void exportPassesFiltersAndSetsFilename() throws Exception {
        when(exportService.export(new BookSearchCriteria("java", 2L, null, null, 2000, null, true)))
                .thenReturn(new ExcelFile("sach-20261212.xlsx", new byte[] {1}));
        mockMvc.perform(get("/api/books/export").param("keyword", "java").param("categoryId", "2")
                        .param("yearFrom", "2000").param("available", "true").with(importer()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("sach-20261212.xlsx")));
    }

    @Test
    void exportWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("/api/books/export").with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }
}
