package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.service.NotificationService;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationQueueServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    ReservationRepository reservations;
    @Mock
    NotificationService notifications;
    @Mock
    LoanRulesService loanRules;

    ReservationQueueService service;

    @BeforeEach
    void setUp() {
        LoanRules rules = new LoanRules();
        rules.setHoldDays(3);
        when(loanRules.current()).thenReturn(rules);
        service = new ReservationQueueService(reservations, notifications, loanRules, CLOCK);
    }

    private static BookCopy copy() {
        Book book = new Book();
        book.setId(10L);
        book.setTitle("Clean Code");
        BookCopy copy = new BookCopy();
        copy.setId(1L);
        copy.setBook(book);
        copy.setStatus(CopyStatus.BORROWED);
        return copy;
    }

    @Test
    void noOneWaitingMakesCopyAvailable() {
        BookCopy copy = copy();
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.empty());

        Optional<Reservation> result = service.releaseCopy(copy);

        assertThat(result).isEmpty();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
        verify(reservations, never()).save(any());
        verify(notifications, never()).notify(any(), any(), any(), any());
    }

    @Test
    void firstWaitingReservationBecomesReadyWithHoldDeadline() {
        BookCopy copy = copy();
        Book book = copy.getBook();
        Reader reader = new Reader();
        reader.setId(9L);
        Reservation waiting = new Reservation();
        waiting.setBook(book);
        waiting.setReader(reader);
        waiting.setStatus(ReservationStatus.WAITING);
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(waiting));

        Optional<Reservation> result = service.releaseCopy(copy);

        assertThat(result).containsSame(waiting);
        assertThat(waiting.getStatus()).isEqualTo(ReservationStatus.READY);
        assertThat(waiting.getReadyAt()).isEqualTo(CLOCK.instant());
        assertThat(waiting.getHoldUntil()).isEqualTo(CLOCK.instant().plusSeconds(3 * 24 * 3600L));
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.RESERVED);
        verify(reservations).save(waiting);
        verify(notifications).notify(eq(reader), eq(NotificationType.RESERVATION_READY), any(), any());
    }
}
