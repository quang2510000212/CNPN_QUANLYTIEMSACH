package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    ReservationRepository reservations;
    @Mock
    BookRepository books;
    @Mock
    ReaderRepository readers;
    @Mock
    BookCopyRepository copies;
    @Mock
    LoanItemRepository loanItems;
    @Mock
    NotificationRepository notifications;
    @Mock
    LoanRulesService loanRules;

    ReservationService service;

    @BeforeEach
    void setUp() {
        LoanRules rules = new LoanRules();
        rules.setHoldDays(3);
        when(loanRules.current()).thenReturn(rules);
        ReservationQueueService queue = new ReservationQueueService(reservations,
                new vn.edu.hutech.thuvien.notification.service.NotificationService(notifications, CLOCK), loanRules, CLOCK);
        service = new ReservationService(reservations, books, readers, copies, loanItems, queue, CLOCK);
        when(readers.findById(7L)).thenReturn(Optional.of(reader(7L, "kc-7")));
        when(books.findById(10L)).thenReturn(Optional.of(book(10L)));
        when(copies.existsByBookIdAndStatus(10L, CopyStatus.AVAILABLE)).thenReturn(false);
        when(reservations.existsByBookIdAndReaderIdAndStatusIn(any(), any(), anyCollection())).thenReturn(false);
        when(loanItems.countActiveByReaderIdAndBookId(any(), any())).thenReturn(0L);
        when(reservations.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(900L);
            }
            return r;
        });
    }

    private static Book book(long id) {
        Book b = new Book();
        b.setId(id);
        b.setTitle("Sách " + id);
        return b;
    }

    private static Reader reader(long id, String keycloakId) {
        Reader r = new Reader();
        r.setId(id);
        r.setFullName("Độc giả " + id);
        r.setCardNumber("DG00000" + id);
        r.setKeycloakUserId(keycloakId);
        return r;
    }

    private static Reservation reservation(long id, long bookId, long readerId, ReservationStatus status) {
        Reservation r = new Reservation();
        r.setId(id);
        r.setBook(book(bookId));
        r.setReader(reader(readerId, "kc-" + readerId));
        r.setStatus(status);
        r.setCreatedAt(Instant.parse("2026-12-01T00:00:00Z").plusSeconds(id));
        return r;
    }

    private static BookCopy copy(long id, long bookId, CopyStatus status) {
        BookCopy c = new BookCopy();
        c.setId(id);
        c.setBook(book(bookId));
        c.setBarcode("BC" + id);
        c.setStatus(status);
        return c;
    }

    @Test
    void createPutsReaderAtEndOfQueue() {
        Reservation first = reservation(1, 10, 3, ReservationStatus.WAITING);
        Reservation mine = reservation(900, 10, 7, ReservationStatus.WAITING);
        when(reservations.findQueueByBookIds(any(), any())).thenReturn(List.of(first, mine));

        ReservationResponse res = service.create(7L, 10L);

        assertThat(res.id()).isEqualTo(900L);
        assertThat(res.status()).isEqualTo(ReservationStatus.WAITING);
        assertThat(res.queuePosition()).isEqualTo(2);
        assertThat(res.book().title()).isEqualTo("Sách 10");
        assertThat(res.reader().cardNumber()).isEqualTo("DG000007");
    }

    @Test
    void createRejectsWhenCopyAvailable() {
        when(copies.existsByBookIdAndStatus(10L, CopyStatus.AVAILABLE)).thenReturn(true);
        assertThatThrownBy(() -> service.create(7L, 10L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("sẵn sàng");
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void createRejectsDuplicateReservation() {
        when(reservations.existsByBookIdAndReaderIdAndStatusIn(any(), any(), anyCollection())).thenReturn(true);
        assertThatThrownBy(() -> service.create(7L, 10L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã đặt trước");
    }

    @Test
    void createRejectsWhenAlreadyBorrowingTheBook() {
        when(loanItems.countActiveByReaderIdAndBookId(7L, 10L)).thenReturn(1L);
        assertThatThrownBy(() -> service.create(7L, 10L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("đang mượn");
    }

    @Test
    void createUnknownBookIsNotFound() {
        when(books.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(7L, 99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void listMineComputesQueuePositionOnlyForWaiting() {
        Reservation other = reservation(1, 10, 3, ReservationStatus.WAITING);
        Reservation waiting = reservation(2, 10, 7, ReservationStatus.WAITING);
        Reservation ready = reservation(3, 11, 7, ReservationStatus.READY);
        when(reservations.findByReaderIdWithDetails(7L)).thenReturn(List.of(ready, waiting));
        when(reservations.findQueueByBookIds(Set.of(10L), ReservationStatus.WAITING))
                .thenReturn(List.of(other, waiting));

        List<ReservationResponse> list = service.listMine(7L);

        assertThat(list).hasSize(2);
        assertThat(list.get(0).queuePosition()).isNull();
        assertThat(list.get(1).queuePosition()).isEqualTo(2);
    }

    @Test
    void cancelWaitingJustCancels() {
        Reservation r = reservation(5, 10, 7, ReservationStatus.WAITING);
        when(reservations.findByIdAndReaderId(5L, 7L)).thenReturn(Optional.of(r));

        service.cancel(5L, 7L);

        assertThat(r.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        verify(copies, never()).findByBookIdAndStatusOrderById(any(), any());
    }

    @Test
    void cancelReadyPassesCopyToNextWaitingReader() {
        Reservation r = reservation(5, 10, 7, ReservationStatus.READY);
        Reservation next = reservation(6, 10, 3, ReservationStatus.WAITING);
        BookCopy held = copy(1, 10, CopyStatus.RESERVED);
        when(reservations.findByIdAndReaderId(5L, 7L)).thenReturn(Optional.of(r));
        when(copies.findByBookIdAndStatusOrderById(10L, CopyStatus.RESERVED)).thenReturn(List.of(held));
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(next));

        service.cancel(5L, 7L);

        assertThat(r.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(next.getStatus()).isEqualTo(ReservationStatus.READY);
        assertThat(next.getHoldUntil()).isEqualTo(Instant.parse("2026-12-15T03:00:00Z"));
        assertThat(held.getStatus()).isEqualTo(CopyStatus.RESERVED);
    }

    @Test
    void cancelReadyWithNobodyWaitingMakesCopyAvailable() {
        Reservation r = reservation(5, 10, 7, ReservationStatus.READY);
        BookCopy held = copy(1, 10, CopyStatus.RESERVED);
        when(reservations.findByIdAndReaderId(5L, 7L)).thenReturn(Optional.of(r));
        when(copies.findByBookIdAndStatusOrderById(10L, CopyStatus.RESERVED)).thenReturn(List.of(held));
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.empty());

        service.cancel(5L, 7L);

        assertThat(held.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void cancelSomeoneElsesReservationIsNotFound() {
        when(reservations.findByIdAndReaderId(5L, 7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.cancel(5L, 7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void cancelFinishedReservationIsRejected() {
        Reservation r = reservation(5, 10, 7, ReservationStatus.FULFILLED);
        when(reservations.findByIdAndReaderId(5L, 7L)).thenReturn(Optional.of(r));
        assertThatThrownBy(() -> service.cancel(5L, 7L)).isInstanceOf(BusinessException.class);
        assertThat(r.getStatus()).isEqualTo(ReservationStatus.FULFILLED);
    }
}
