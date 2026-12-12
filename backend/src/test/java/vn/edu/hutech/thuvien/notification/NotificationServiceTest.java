package vn.edu.hutech.thuvien.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.notification.entity.Notification;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.notification.service.NotificationService;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    NotificationRepository repository;

    NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(repository, CLOCK);
    }

    private static Reader reader(String keycloakId) {
        Reader reader = new Reader();
        ReflectionTestUtils.setField(reader, "id", 9L);
        reader.setKeycloakUserId(keycloakId);
        return reader;
    }

    private static Notification notification(long id, boolean read) {
        Notification n = new Notification();
        n.setId(id);
        n.setRecipientKeycloakId("u1");
        n.setType(NotificationType.SYSTEM);
        n.setTitle("Tiêu đề");
        n.setMessage("Nội dung");
        n.setRead(read);
        n.setCreatedAt(Instant.parse("2026-12-11T03:00:00Z"));
        return n;
    }

    @Test
    void notifyStoresForReaderAccount() {
        when(repository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        service.notify(reader("kc-1"), NotificationType.DUE_SOON, "Sắp đến hạn", "Nội dung");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getRecipientKeycloakId()).isEqualTo("kc-1");
        assertThat(saved.getReaderId()).isEqualTo(9L);
        assertThat(saved.getType()).isEqualTo(NotificationType.DUE_SOON);
        assertThat(saved.isRead()).isFalse();
        assertThat(saved.getCreatedAt()).isEqualTo(CLOCK.instant());
    }

    @Test
    void notifySkipsReaderWithoutAccount() {
        assertThat(service.notify(reader(null), NotificationType.SYSTEM, "a", "b")).isNull();
        assertThat(service.notify(null, NotificationType.SYSTEM, "a", "b")).isNull();
        verify(repository, never()).save(any());
    }

    @Test
    void listUsesUnreadFilterOnlyWhenAsked() {
        when(repository.findByRecipientKeycloakIdAndReadFalse(org.mockito.ArgumentMatchers.eq("u1"),
                any(Pageable.class))).thenReturn(new PageImpl<>(List.of(notification(1, false))));
        when(repository.findByRecipientKeycloakId(org.mockito.ArgumentMatchers.eq("u1"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(notification(1, false), notification(2, true))));

        assertThat(service.list("u1", true, 0, 20).content()).hasSize(1);
        assertThat(service.list("u1", false, 0, 20).content()).hasSize(2);
    }

    @Test
    void markReadOnlyForOwner() {
        Notification n = notification(5, false);
        when(repository.findByIdAndRecipientKeycloakId(5L, "u1")).thenReturn(Optional.of(n));
        when(repository.findByIdAndRecipientKeycloakId(5L, "other")).thenReturn(Optional.empty());

        service.markRead("u1", 5L);
        assertThat(n.isRead()).isTrue();
        assertThatThrownBy(() -> service.markRead("other", 5L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void markAllReadFlagsEveryUnread() {
        List<Notification> unread = List.of(notification(1, false), notification(2, false));
        when(repository.findByRecipientKeycloakIdAndReadFalse("u1")).thenReturn(unread);

        service.markAllRead("u1");

        assertThat(unread).allMatch(Notification::isRead);
        verify(repository).saveAll(unread);
    }

    @Test
    void unreadCountDelegates() {
        when(repository.countByRecipientKeycloakIdAndReadFalse("u1")).thenReturn(3L);
        assertThat(service.unreadCount("u1")).isEqualTo(3);
    }
}
