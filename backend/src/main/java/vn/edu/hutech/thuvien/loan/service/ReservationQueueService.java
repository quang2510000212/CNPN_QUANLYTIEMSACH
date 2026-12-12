package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.notification.entity.Notification;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

/**
 * Hàng đợi đặt trước: khi một bản sao được trả/nhả, chuyển cho người chờ lâu nhất (reservation READY, bản sao
 * RESERVED, có thông báo) hoặc trả về AVAILABLE nếu không có ai chờ. Dùng chung cho trả sách, hủy và hết hạn giữ sách.
 */
@Service
public class ReservationQueueService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReservationRepository reservations;
    private final NotificationRepository notifications;
    private final LoanRulesService loanRules;
    private final Clock clock;

    public ReservationQueueService(ReservationRepository reservations, NotificationRepository notifications,
                                   LoanRulesService loanRules, Clock clock) {
        this.reservations = reservations;
        this.notifications = notifications;
        this.loanRules = loanRules;
        this.clock = clock;
    }

    /**
     * Nhả bản sao (đã kiểm tra tốt) về hàng đợi của đầu sách.
     *
     * @return reservation vừa chuyển READY, hoặc empty nếu bản sao thành AVAILABLE
     */
    @Transactional
    public Optional<Reservation> releaseCopy(BookCopy copy) {
        Optional<Reservation> next = reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(
                copy.getBook().getId(), ReservationStatus.WAITING);
        if (next.isEmpty()) {
            copy.setStatus(CopyStatus.AVAILABLE);
            return Optional.empty();
        }
        Reservation reservation = next.get();
        Instant now = clock.instant();
        reservation.setStatus(ReservationStatus.READY);
        reservation.setReadyAt(now);
        reservation.setHoldUntil(now.plus(loanRules.current().getHoldDays(), ChronoUnit.DAYS));
        reservations.save(reservation);
        copy.setStatus(CopyStatus.RESERVED);
        notifyReady(reservation);
        return Optional.of(reservation);
    }

    private void notifyReady(Reservation reservation) {
        Reader reader = reservation.getReader();
        if (reader.getKeycloakUserId() == null) {
            return; // độc giả chưa có tài khoản đăng nhập: không có người nhận thông báo
        }
        String until = DATE.format(ZonedDateTime.ofInstant(reservation.getHoldUntil(), ClockConfig.ZONE));
        Notification n = new Notification();
        n.setRecipientKeycloakId(reader.getKeycloakUserId());
        n.setReaderId(reader.getId());
        n.setType(NotificationType.RESERVATION_READY);
        n.setTitle("Sách đặt trước đã sẵn sàng");
        n.setMessage("Sách \"" + reservation.getBook().getTitle() + "\" bạn đặt trước đã sẵn sàng. "
                + "Vui lòng đến thư viện nhận sách trước ngày " + until + ".");
        n.setCreatedAt(reservation.getReadyAt());
        notifications.save(n);
    }
}
