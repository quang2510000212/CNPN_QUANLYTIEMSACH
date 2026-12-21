package vn.edu.hutech.thuvien.notification.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.notification.service.NotificationResponse;
import vn.edu.hutech.thuvien.notification.service.NotificationService;

/** Thông báo của người đăng nhập (docs/api-contract.md mục 8); người nhận lấy từ sub của JWT. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<NotificationResponse> list(
            JwtAuthenticationToken auth,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(auth.getToken().getSubject(), unreadOnly, page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(JwtAuthenticationToken auth) {
        return Map.of("count", service.unreadCount(auth.getToken().getSubject()));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(JwtAuthenticationToken auth, @PathVariable Long id) {
        service.markRead(auth.getToken().getSubject(), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(JwtAuthenticationToken auth) {
        service.markAllRead(auth.getToken().getSubject());
    }
}
