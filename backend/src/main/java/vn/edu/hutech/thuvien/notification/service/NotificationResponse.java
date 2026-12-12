package vn.edu.hutech.thuvien.notification.service;

import java.time.Instant;

import vn.edu.hutech.thuvien.notification.entity.Notification;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;

/** Notification theo docs/api-contract.md mục 8. */
public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        boolean read,
        Instant createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.isRead(),
                n.getCreatedAt());
    }
}
