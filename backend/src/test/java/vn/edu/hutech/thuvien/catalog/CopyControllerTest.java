package vn.edu.hutech.thuvien.catalog;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.service.CopyResponse;
import vn.edu.hutech.thuvien.catalog.service.CopyService;
import vn.edu.hutech.thuvien.catalog.web.CopyController;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(CopyController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class CopyControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    CopyService copyService;

    private static CopyResponse copy() {
        return new CopyResponse(1L, 5L, "BC001", "A1", CopyStatus.AVAILABLE);
    }

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/books/5/copies")).andExpect(status().isUnauthorized());
    }

    @Test
    void listWithoutBookViewReturns403() throws Exception {
        mockMvc.perform(get("/api/books/5/copies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("LOAN_VIEW_OWN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void listWithBookViewReturnsCopies() throws Exception {
        when(copyService.list(5L)).thenReturn(List.of(copy()));
        mockMvc.perform(get("/api/books/5/copies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].barcode").value("BC001"))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));
    }

    @Test
    void postWithoutBookManageReturns403() throws Exception {
        mockMvc.perform(post("/api/books/5/copies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"barcode\":\"BC001\"}"))
                .andExpect(status().isForbidden());
        verify(copyService, never()).create(any(), any());
    }

    @Test
    void postCreatesAndReturns201() throws Exception {
        when(copyService.create(eq(5L), any())).thenReturn(copy());
        mockMvc.perform(post("/api/books/5/copies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"barcode\":\"BC001\",\"shelfLocation\":\"A1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void postBlankBarcodeReturns400() throws Exception {
        mockMvc.perform(post("/api/books/5/copies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"barcode\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("barcode"));
    }

    @Test
    void postDuplicateBarcodeReturns409() throws Exception {
        when(copyService.create(eq(5L), any())).thenThrow(new ConflictException("Mã vạch đã tồn tại"));
        mockMvc.perform(post("/api/books/5/copies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"barcode\":\"BC001\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void putToBorrowedReturns400() throws Exception {
        when(copyService.update(eq(1L), any())).thenThrow(new BusinessException("Không đổi tay sang BORROWED"));
        mockMvc.perform(put("/api/copies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shelfLocation\":\"A1\",\"status\":\"BORROWED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putWithoutStatusReturns400() throws Exception {
        mockMvc.perform(put("/api/copies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shelfLocation\":\"A1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putUpdatesCopy() throws Exception {
        when(copyService.update(eq(1L), any())).thenReturn(copy());
        mockMvc.perform(put("/api/copies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shelfLocation\":\"A1\",\"status\":\"DAMAGED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void deleteBorrowedReturns409() throws Exception {
        doThrow(new ConflictException("đang mượn")).when(copyService).delete(1L);
        mockMvc.perform(delete("/api/copies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(delete("/api/copies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/copies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isNoContent());
    }
}
