package vn.edu.hutech.thuvien.notification;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.config.SecurityConfig;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.service.NotificationResponse;
import vn.edu.hutech.thuvien.notification.service.NotificationService;
import vn.edu.hutech.thuvien.notification.web.NotificationController;
import vn.edu.hutech.thuvien.security.JsonSecurityHandlers;
import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;
import vn.edu.hutech.thuvien.security.PermissionService;

@WebMvcTest(NotificationController.class)
@Import({SecurityConfig.class, KeycloakJwtConverter.class, JsonSecurityHandlers.class})
class NotificationControllerTest {

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    PermissionService permissionService;
    @MockitoBean
    NotificationService service;

    private static RequestPostProcessor user() {
        return jwt().jwt(j -> j.subject("u1"));
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/notifications/unread-count")).andExpect(status().isUnauthorized());
    }

    @Test
    void listUsesSubjectOfToken() throws Exception {
        NotificationResponse n = new NotificationResponse(1L, NotificationType.DUE_SOON, "Sắp đến hạn", "Nội dung",
                false, Instant.parse("2026-12-12T00:00:00Z"));
        when(service.list("u1", true, 0, 20)).thenReturn(new PageResponse<>(List.of(n), 0, 20, 1, 1));
        mockMvc.perform(get("/api/notifications").param("unreadOnly", "true").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("DUE_SOON"))
                .andExpect(jsonPath("$.content[0].read").value(false));
    }

    @Test
    void unreadCountReturnsObject() throws Exception {
        when(service.unreadCount("u1")).thenReturn(4L);
        mockMvc.perform(get("/api/notifications/unread-count").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(4));
    }

    @Test
    void markReadReturns204AndForeignIdReturns404() throws Exception {
        mockMvc.perform(post("/api/notifications/3/read").with(user())).andExpect(status().isNoContent());
        verify(service).markRead("u1", 3L);

        doThrow(new NotFoundException("Không tìm thấy thông báo")).when(service).markRead("u1", 99L);
        mockMvc.perform(post("/api/notifications/99/read").with(user())).andExpect(status().isNotFound());
    }

    @Test
    void readAllReturns204() throws Exception {
        mockMvc.perform(post("/api/notifications/read-all").with(user())).andExpect(status().isNoContent());
        verify(service).markAllRead("u1");
    }
}
