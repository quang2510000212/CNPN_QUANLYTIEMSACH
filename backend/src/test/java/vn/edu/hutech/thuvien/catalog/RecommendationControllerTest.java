package vn.edu.hutech.thuvien.catalog;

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
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hutech.thuvien.catalog.service.BookSummary;
import vn.edu.hutech.thuvien.catalog.service.RecommendationService;
import vn.edu.hutech.thuvien.catalog.web.RecommendationController;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(RecommendationController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class RecommendationControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    RecommendationService service;

    private static BookSummary summary(long id) {
        return new BookSummary(id, "978", "Sách " + id, List.of(), null, null, 2020, null, 2, 1);
    }

    @Test
    void similarIsPublicAndUsesDefaultLimit() throws Exception {
        when(service.similar(5L, 6)).thenReturn(List.of(summary(7)));
        mockMvc.perform(get("/api/books/5/similar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].availableCopies").value(1));
    }

    @Test
    void similarOfUnknownBookReturns404() throws Exception {
        when(service.similar(99L, 3)).thenThrow(new NotFoundException("Không tìm thấy sách"));
        mockMvc.perform(get("/api/books/99/similar").param("limit", "3")).andExpect(status().isNotFound());
    }

    @Test
    void recommendationsRequireLoginAndUseSubject() throws Exception {
        mockMvc.perform(get("/api/me/recommendations")).andExpect(status().isUnauthorized());

        when(service.recommendFor("u1", 10)).thenReturn(List.of(summary(3), summary(4)));
        mockMvc.perform(get("/api/me/recommendations").with(jwt().jwt(j -> j.subject("u1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(3));
    }
}
