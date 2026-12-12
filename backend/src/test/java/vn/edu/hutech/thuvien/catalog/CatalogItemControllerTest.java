package vn.edu.hutech.thuvien.catalog;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import vn.edu.hutech.thuvien.catalog.service.AuthorService;
import vn.edu.hutech.thuvien.catalog.service.CatalogItemResponse;
import vn.edu.hutech.thuvien.catalog.service.CategoryService;
import vn.edu.hutech.thuvien.catalog.service.PublisherService;
import vn.edu.hutech.thuvien.catalog.web.AuthorController;
import vn.edu.hutech.thuvien.catalog.web.CategoryController;
import vn.edu.hutech.thuvien.catalog.web.PublisherController;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest({CategoryController.class, AuthorController.class, PublisherController.class})
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class CatalogItemControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PermissionService permissionService;

    @MockitoBean
    CategoryService categoryService;

    @MockitoBean
    AuthorService authorService;

    @MockitoBean
    PublisherService publisherService;

    @Test
    void getWithoutTokenIsPublic() throws Exception {
        when(categoryService.list()).thenReturn(List.of(new CatalogItemResponse(1L, "Tin học", null)));
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Tin học"));
        mockMvc.perform(get("/api/authors")).andExpect(status().isOk());
        mockMvc.perform(get("/api/publishers")).andExpect(status().isOk());
    }

    @Test
    void postWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"A\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postWithoutBookManageReturns403() throws Exception {
        mockMvc.perform(post("/api/authors")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_VIEW")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Nguyễn Nhật Ánh\"}"))
                .andExpect(status().isForbidden());
        verify(authorService, never()).create(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void postWithBlankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/publishers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \",\"description\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
    }

    @Test
    void postCreatesAndReturns201() throws Exception {
        when(categoryService.create("Tin học", "Sách CNTT")).thenReturn(new CatalogItemResponse(5L, "Tin học", "Sách CNTT"));
        mockMvc.perform(post("/api/categories")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tin học\",\"description\":\"Sách CNTT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void deleteInUseReturns409() throws Exception {
        org.mockito.Mockito.doThrow(new ConflictException("đang có sách sử dụng")).when(categoryService).delete(3L);
        mockMvc.perform(delete("/api/categories/3")
                        .with(jwt().authorities(new SimpleGrantedAuthority("BOOK_MANAGE"))))
                .andExpect(status().isConflict());
    }
}
