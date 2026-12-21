package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationExpiryServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-16T17:05:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    ReservationRepository reservations;
    @Mock
    BookCopyRepository copies;
    @Mock
    NotificationRepository notifications;
    @Mock
    LoanRulesService loanRules;

    private ReservationExpiryService expiryService() {
        LoanRules rules = new LoanRules();
        rules.setHoldDays(3);
        when(loanRules.current()).thenReturn(rules);
        ReservationQueueService queue = new ReservationQueueService(reservations,
                new vn.edu.hutech.thuvien.notification.service.NotificationService(notifications, CLOCK), loanRules, CLOCK);
        ReservationService reservationService = new ReservationService(reservations, null, null, copies, null,
                queue, CLOCK);
        return new ReservationExpiryService(reservations, reservationService, CLOCK);
    }

    private static Reservation ready(long id, long readerId) {
        Book book = new Book();
        book.setId(10L);
        book.setTitle("Clean Code");
        Reader reader = new Reader();
        reader.setId(readerId);
        Reservation r = new Reservation();
        r.setId(id);
        r.setBook(book);
        r.setReader(reader);
        r.setStatus(ReservationStatus.READY);
        return r;
    }

    private static BookCopy reservedCopy() {
        Book book = new Book();
        book.setId(10L);
        BookCopy c = new BookCopy();
        c.setId(1L);
        c.setBook(book);
        c.setStatus(CopyStatus.RESERVED);
        return c;
    }

    @Test
    void expiredReservationFreesCopy() {
        Reservation expired = ready(1, 7);
        BookCopy copy = reservedCopy();
        when(reservations.findExpired(ReservationStatus.READY, CLOCK.instant())).thenReturn(List.of(expired));
        when(copies.findByBookIdAndStatusOrderById(10L, CopyStatus.RESERVED)).thenReturn(List.of(copy));
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.empty());

        int count = expiryService().expireOverdue();

        assertThat(count).isEqualTo(1);
        assertThat(expired.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void expiredReservationPassesCopyToNextWaitingReader() {
        Reservation expired = ready(1, 7);
        Reservation next = ready(2, 8);
        next.setStatus(ReservationStatus.WAITING);
        next.getReader().setKeycloakUserId("kc-8");
        BookCopy copy = reservedCopy();
        when(reservations.findExpired(ReservationStatus.READY, CLOCK.instant())).thenReturn(List.of(expired));
        when(copies.findByBookIdAndStatusOrderById(10L, CopyStatus.RESERVED)).thenReturn(List.of(copy));
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(next));

        expiryService().expireOverdue();

        assertThat(expired.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(next.getStatus()).isEqualTo(ReservationStatus.READY);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.RESERVED);
        verify(notifications).save(any());
    }

    @Test
    void nothingExpiredDoesNothing() {
        when(reservations.findExpired(ReservationStatus.READY, CLOCK.instant())).thenReturn(List.of());

        assertThat(expiryService().expireOverdue()).isZero();
        verify(copies, never()).findByBookIdAndStatusOrderById(any(), any());
    }
}
