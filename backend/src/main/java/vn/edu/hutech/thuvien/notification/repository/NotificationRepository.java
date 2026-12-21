package vn.edu.hutech.thuvien.notification.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientKeycloakId(String recipientKeycloakId, Pageable pageable);

    Page<Notification> findByRecipientKeycloakIdAndReadFalse(String recipientKeycloakId, Pageable pageable);

    List<Notification> findByRecipientKeycloakIdAndReadFalse(String recipientKeycloakId);

    long countByRecipientKeycloakIdAndReadFalse(String recipientKeycloakId);

    /** Thông báo theo id nhưng chỉ khi thuộc về người nhận (sub của JWT). */
    Optional<Notification> findByIdAndRecipientKeycloakId(Long id, String recipientKeycloakId);

    /** Đã có thông báo cùng loại cho đối tượng {@code refId} từ thời điểm {@code since} (đầu ngày) chưa. */
    boolean existsByTypeAndRefIdAndCreatedAtGreaterThanEqual(NotificationType type, Long refId, Instant since);
}
