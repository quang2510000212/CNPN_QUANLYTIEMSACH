package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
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
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoanServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** 2026-12-12 10:00 giờ Việt Nam. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"), ZONE);

    @Mock
    ReaderRepository readers;
    @Mock
    LoanRepository loans;
    @Mock
    LoanItemRepository loanItems;
    @Mock
    BookCopyRepository copies;
    @Mock
    FineRepository fines;
    @Mock
    ReservationRepository reservations;
    @Mock
    LoanRulesService loanRules;

    LoanService service;

    @BeforeEach
    void setUp() {
        service = new LoanService(readers, loans, loanItems, copies, fines, reservations, loanRules, CLOCK);
        LoanRules rules = new LoanRules();
        rules.setLoanDays(14);
        rules.setMaxBooksStudent(5);
        rules.setMaxBooksLecturer(10);
        when(loanRules.current()).thenReturn(rules);
        when(loans.save(any(Loan.class))).thenAnswer(inv -> {
            Loan l = inv.getArgument(0);
            l.setId(500L);
            return l;
        });
    }

    private static Reader reader(long id, ReaderType type, LocalDate expiry, ReaderStatus status) {
        Reader r = new Reader();
        r.setId(id);
        r.setCardNumber("DG00000" + id);
        r.setFullName("Độc giả " + id);
        r.setType(type);
        r.setCardExpiry(expiry);
        r.setStatus(status);
        return r;
    }

    private static Reader okReader() {
        return reader(7, ReaderType.STUDENT, LocalDate.of(2027, 6, 1), ReaderStatus.ACTIVE);
    }

    private static BookCopy copy(long id, long bookId, String barcode, CopyStatus status) {
        Book book = new Book();
        book.setId(bookId);
        book.setTitle("Sách " + bookId);
        BookCopy c = new BookCopy();
        c.setId(id);
        c.setBarcode(barcode);
        c.setBook(book);
        c.setStatus(status);
        return c;
    }

    private void givenReader(Reader reader, long active, long unpaid) {
        when(readers.findById(reader.getId())).thenReturn(Optional.of(reader));
        when(readers.findByCardNumber(reader.getCardNumber())).thenReturn(Optional.of(reader));
        when(loanItems.countActiveByReaderId(reader.getId())).thenReturn(active);
        when(fines.countByReaderIdAndStatus(reader.getId(), FineStatus.UNPAID)).thenReturn(unpaid);
    }

    @Test
    void checkEligibleReader() {
        Reader r = okReader();
        givenReader(r, 2, 0);

        LoanCheckResponse res = service.check(r.getCardNumber());

        assertThat(res.eligible()).isTrue();
        assertThat(res.reasons()).isEmpty();
        assertThat(res.activeLoans()).isEqualTo(2);
        assertThat(res.maxBooks()).isEqualTo(5);
        assertThat(res.unpaidFines()).isZero();
    }

    @Test
    void checkExpiredCard() {
        Reader r = reader(7, ReaderType.STUDENT, LocalDate.of(2026, 12, 11), ReaderStatus.ACTIVE);
        givenReader(r, 0, 0);

        LoanCheckResponse res = service.check(r.getCardNumber());

        assertThat(res.eligible()).isFalse();
        assertThat(res.reasons()).anyMatch(s -> s.contains("hết hạn"));
    }

    @Test
    void checkCardExpiringTodayIsStillValid() {
        Reader r = reader(7, ReaderType.STUDENT, LocalDate.of(2026, 12, 12), ReaderStatus.ACTIVE);
        givenReader(r, 0, 0);
        assertThat(service.check(r.getCardNumber()).eligible()).isTrue();
    }

    @Test
    void checkLockedCardMaxBooksAndUnpaidFines() {
        Reader r = reader(7, ReaderType.STUDENT, LocalDate.of(2027, 6, 1), ReaderStatus.LOCKED);
        givenReader(r, 5, 2);

        LoanCheckResponse res = service.check(r.getCardNumber());

        assertThat(res.eligible()).isFalse();
        assertThat(res.reasons()).hasSize(3);
        assertThat(res.reasons()).anyMatch(s -> s.contains("khóa"));
        assertThat(res.reasons()).anyMatch(s -> s.contains("tối đa"));
        assertThat(res.reasons()).anyMatch(s -> s.contains("phạt"));
        assertThat(res.unpaidFines()).isEqualTo(2);
    }

    @Test
    void checkLecturerHasHigherLimit() {
        Reader r = reader(8, ReaderType.LECTURER, LocalDate.of(2027, 6, 1), ReaderStatus.ACTIVE);
        givenReader(r, 5, 0);

        LoanCheckResponse res = service.check(r.getCardNumber());

        assertThat(res.eligible()).isTrue();
        assertThat(res.maxBooks()).isEqualTo(10);
    }

    @Test
    void checkUnknownCardThrowsNotFound() {
        when(readers.findByCardNumber("XX")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.check("XX")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void createBorrowsAvailableCopies() {
        Reader r = okReader();
        givenReader(r, 1, 0);
        BookCopy c1 = copy(1, 10, "BC1", CopyStatus.AVAILABLE);
        BookCopy c2 = copy(2, 11, "BC2", CopyStatus.AVAILABLE);
        when(copies.findAllByBarcodeForUpdate(List.of("BC1", "BC2"))).thenReturn(List.of(c1, c2));

        LoanResponse res = service.create("thuthu", 7L, List.of("BC1", "BC2"));

        assertThat(res.id()).isEqualTo(500L);
        assertThat(res.createdBy()).isEqualTo("thuthu");
        assertThat(res.reader().cardNumber()).isEqualTo("DG000007");
        assertThat(res.items()).hasSize(2);
        assertThat(res.items()).allMatch(i -> i.dueDate().equals(LocalDate.of(2026, 12, 26)));
        assertThat(c1.getStatus()).isEqualTo(CopyStatus.BORROWED);
        assertThat(c2.getStatus()).isEqualTo(CopyStatus.BORROWED);
    }

    @Test
    void createRejectsExpiredCard() {
        Reader r = reader(7, ReaderType.STUDENT, LocalDate.of(2026, 1, 1), ReaderStatus.ACTIVE);
        givenReader(r, 0, 0);

        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("hết hạn");
        verify(loans, never()).save(any(Loan.class));
    }

    @Test
    void createRejectsWhenTotalExceedsMax() {
        Reader r = okReader();
        givenReader(r, 4, 0);

        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1", "BC2")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Vượt số sách");
        verify(loans, never()).save(any(Loan.class));
    }

    @Test
    void createRejectsReaderWithUnpaidFines() {
        Reader r = okReader();
        givenReader(r, 0, 1);

        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("phạt");
    }

    @Test
    void createRejectsDuplicateBarcodes() {
        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1", " BC1 ")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("trùng");
    }

    @Test
    void createRejectsUnknownBarcode() {
        Reader r = okReader();
        givenReader(r, 0, 0);
        when(copies.findAllByBarcodeForUpdate(List.of("BC1", "NOPE")))
                .thenReturn(List.of(copy(1, 10, "BC1", CopyStatus.AVAILABLE)));

        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1", "NOPE")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("NOPE");
    }

    @Test
    void createRejectsCopyNotAvailable() {
        Reader r = okReader();
        givenReader(r, 0, 0);
        BookCopy borrowed = copy(1, 10, "BC1", CopyStatus.BORROWED);
        when(copies.findAllByBarcodeForUpdate(List.of("BC1"))).thenReturn(List.of(borrowed));

        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("đang được mượn");
        assertThat(borrowed.getStatus()).isEqualTo(CopyStatus.BORROWED);
    }

    @Test
    void createRejectsCopyReservedForAnotherReader() {
        Reader r = okReader();
        givenReader(r, 0, 0);
        BookCopy reserved = copy(1, 10, "BC1", CopyStatus.RESERVED);
        when(copies.findAllByBarcodeForUpdate(List.of("BC1"))).thenReturn(List.of(reserved));
        when(reservations.findFirstByBookIdAndReaderIdAndStatus(10L, 7L, ReservationStatus.READY))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create("thuthu", 7L, List.of("BC1")))
                .isInstanceOf(BusinessException.class).hasMessageContaining("đặt trước");
        assertThat(reserved.getStatus()).isEqualTo(CopyStatus.RESERVED);
    }

    @Test
    void createFulfilsReadyReservationOfSameReader() {
        Reader r = okReader();
        givenReader(r, 0, 0);
        BookCopy reserved = copy(1, 10, "BC1", CopyStatus.RESERVED);
        when(copies.findAllByBarcodeForUpdate(List.of("BC1"))).thenReturn(List.of(reserved));
        Reservation ready = new Reservation();
        ready.setStatus(ReservationStatus.READY);
        when(reservations.findFirstByBookIdAndReaderIdAndStatus(10L, 7L, ReservationStatus.READY))
                .thenReturn(Optional.of(ready));

        LoanResponse res = service.create("thuthu", 7L, List.of("BC1"));

        assertThat(res.items()).hasSize(1);
        assertThat(reserved.getStatus()).isEqualTo(CopyStatus.BORROWED);
        assertThat(ready.getStatus()).isEqualTo(ReservationStatus.FULFILLED);
    }
}
