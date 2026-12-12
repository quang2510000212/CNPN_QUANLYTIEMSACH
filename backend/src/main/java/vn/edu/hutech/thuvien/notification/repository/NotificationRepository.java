package vn.edu.hutech.thuvien.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
