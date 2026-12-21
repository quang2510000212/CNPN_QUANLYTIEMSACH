package vn.edu.hutech.thuvien.notification.service;

import java.time.Clock;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.notification.entity.Notification;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

/**
 * Thông báo trong ứng dụng. Người nhận được xác định bằng Keycloak user id (claim {@code sub} của JWT), lưu ở
 * cột recipient_keycloak_id; mỗi người chỉ thấy và đánh dấu đã đọc thông báo của chính mình.
 */
@Service
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationRepository notifications;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    /**
     * Tạo thông báo cho độc giả. Bỏ qua (trả null) nếu độc giả chưa có tài khoản đăng nhập, vì không có người nhận.
     */
    @Transactional
    public Notification notify(Reader reader, NotificationType type, String title, String message) {
        return notify(reader, type, title, message, null);
    }

    /** Như {@link #notify(Reader, NotificationType, String, String)} kèm {@code refId} của đối tượng liên quan. */
    @Transactional
    public Notification notify(Reader reader, NotificationType type, String title, String message, Long refId) {
        if (reader == null || reader.getKeycloakUserId() == null) {
            return null;
        }
        Notification n = new Notification();
        n.setRecipientKeycloakId(reader.getKeycloakUserId());
        n.setReaderId(reader.getId());
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRefId(refId);
        n.setCreatedAt(clock.instant());
        return notifications.save(n);
    }

    /** Thông báo của người dùng, mới nhất trước; {@code unreadOnly} chỉ lấy thông báo chưa đọc. */
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(String userId, boolean unreadOnly, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Notification> result = unreadOnly
                ? notifications.findByRecipientKeycloakIdAndReadFalse(userId, pageable)
                : notifications.findByRecipientKeycloakId(userId, pageable);
        return PageResponse.of(result, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(String userId) {
        return notifications.countByRecipientKeycloakIdAndReadFalse(userId);
    }

    /** Đánh dấu đã đọc; 404 nếu không tồn tại hoặc không phải của người dùng này. */
    @Transactional
    public void markRead(String userId, Long id) {
        Notification n = notifications.findByIdAndRecipientKeycloakId(id, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo"));
        if (!n.isRead()) {
            n.setRead(true);
            notifications.save(n);
        }
    }

    @Transactional
    public void markAllRead(String userId) {
        List<Notification> unread = notifications.findByRecipientKeycloakIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        notifications.saveAll(unread);
    }
}
