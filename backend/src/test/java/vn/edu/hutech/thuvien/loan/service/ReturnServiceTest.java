package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.ItemCondition;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.loan.web.ReturnItemRequest;
import vn.edu.hutech.thuvien.notification.entity.Notification;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReturnServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** 2026-12-12 10:00 giờ Việt Nam. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"), ZONE);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

    @Mock
    LoanItemRepository loanItems;
    @Mock
    FineRepository fines;
    @Mock
    LoanRulesService loanRules;
    @Mock
    ReservationRepository reservations;
    @Mock
    NotificationRepository notifications;

    ReturnService service;

    @BeforeEach
    void setUp() {
        LoanRules rules = new LoanRules();
        rules.setFinePerDay(5000);
        rules.setDamageFineRate(new BigDecimal("0.50"));
        rules.setLostFineRate(new BigDecimal("1.00"));
        rules.setHoldDays(3);
        when(loanRules.current()).thenReturn(rules);
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(any(), any()))
                .thenReturn(Optional.empty());
        ReservationQueueService queue = new ReservationQueueService(reservations,
                new vn.edu.hutech.thuvien.notification.service.NotificationService(notifications, CLOCK), loanRules, CLOCK);
        service = new ReturnService(loanItems, fines, loanRules, queue, CLOCK);
    }

    private static LoanItem item(long id, LocalDate due, long price) {
        Book book = new Book();
        book.setId(10L);
        book.setTitle("Clean Code");
        book.setPrice(price);
        BookCopy copy = new BookCopy();
        copy.setId(id * 10);
        copy.setBarcode("BC" + id);
        copy.setBook(book);
        copy.setStatus(CopyStatus.BORROWED);
        Reader reader = new Reader();
        reader.setId(7L);
        reader.setFullName("Độc giả");
        reader.setCardNumber("DG000007");
        Loan loan = new Loan();
        loan.setId(100L);
        loan.setReader(reader);
        LoanItem item = new LoanItem();
        item.setId(id);
        item.setLoan(loan);
        item.setCopy(copy);
        item.setDueDate(due);
        return item;
    }

    private void given(LoanItem item) {
        when(loanItems.findAllByIdForUpdate(any())).thenReturn(List.of(item));
    }

    private ReturnResponse giveBack(LoanItem item, ItemCondition condition) {
        given(item);
        return service.returnItems(List.of(new ReturnItemRequest(item.getId(), condition)));
    }

    @Test
    void returnOnDueDateHasNoFine() {
        LoanItem item = item(1, TODAY, 100000);

        ReturnResponse res = giveBack(item, ItemCondition.GOOD);

        assertThat(res.fines()).isEmpty();
        assertThat(res.returned()).hasSize(1);
        assertThat(res.returned().get(0).condition()).isEqualTo(ItemCondition.GOOD);
        assertThat(item.getReturnedAt()).isEqualTo(Instant.parse("2026-12-12T03:00:00Z"));
        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void returnOneDayLateFinesOneDay() {
        LoanItem item = item(1, TODAY.minusDays(1), 100000);

        ReturnResponse res = giveBack(item, ItemCondition.GOOD);

        assertThat(res.fines()).hasSize(1);
        assertThat(res.fines().get(0).reason()).isEqualTo(FineReason.OVERDUE);
        assertThat(res.fines().get(0).amount()).isEqualTo(5000);
        assertThat(res.fines().get(0).status()).isEqualTo(FineStatus.UNPAID);
        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void returnBeforeDueDateHasNoFine() {
        assertThat(giveBack(item(1, TODAY.plusDays(5), 100000), ItemCondition.GOOD).fines()).isEmpty();
    }

    @Test
    void returnDamagedFinesHalfPriceAndMarksCopyDamaged() {
        LoanItem item = item(1, TODAY, 100000);

        ReturnResponse res = giveBack(item, ItemCondition.DAMAGED);

        assertThat(res.fines()).hasSize(1);
        assertThat(res.fines().get(0).reason()).isEqualTo(FineReason.DAMAGED);
        assertThat(res.fines().get(0).amount()).isEqualTo(50000);
        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.DAMAGED);
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void returnDamagedDoesNotGiveCopyToWaitingReader() {
        Reservation waiting = waiting();
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(waiting));
        LoanItem item = item(1, TODAY, 100000);

        giveBack(item, ItemCondition.DAMAGED);

        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.DAMAGED);
        assertThat(waiting.getStatus()).isEqualTo(ReservationStatus.WAITING);
    }

    @Test
    void returnLostLateStacksOverdueAndLostFines() {
        LoanItem item = item(1, TODAY.minusDays(2), 120000);

        ReturnResponse res = giveBack(item, ItemCondition.LOST);

        assertThat(res.fines()).extracting(FineResponse::reason)
                .containsExactly(FineReason.OVERDUE, FineReason.LOST);
        assertThat(res.fines()).extracting(FineResponse::amount).containsExactly(10000L, 120000L);
        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.LOST);
    }

    @Test
    void returnWithWaitingReservationReservesCopyAndNotifies() {
        Reservation waiting = waiting();
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(waiting));
        LoanItem item = item(1, TODAY, 100000);

        ReturnResponse res = giveBack(item, ItemCondition.GOOD);

        assertThat(res.fines()).isEmpty();
        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.RESERVED);
        assertThat(waiting.getStatus()).isEqualTo(ReservationStatus.READY);
        assertThat(waiting.getReadyAt()).isEqualTo(Instant.parse("2026-12-12T03:00:00Z"));
        assertThat(waiting.getHoldUntil()).isEqualTo(Instant.parse("2026-12-15T03:00:00Z"));
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(NotificationType.RESERVATION_READY);
        assertThat(captor.getValue().getRecipientKeycloakId()).isEqualTo("kc-9");
        assertThat(captor.getValue().getReaderId()).isEqualTo(9L);
    }

    @Test
    void returnWithWaitingReaderWithoutAccountStillReservesButSkipsNotification() {
        Reservation waiting = waiting();
        waiting.getReader().setKeycloakUserId(null);
        when(reservations.findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(waiting));
        LoanItem item = item(1, TODAY, 100000);

        giveBack(item, ItemCondition.GOOD);

        assertThat(item.getCopy().getStatus()).isEqualTo(CopyStatus.RESERVED);
        verify(notifications, never()).save(any(Notification.class));
    }

    @Test
    void returnAlreadyReturnedItemIsRejected() {
        LoanItem item = item(1, TODAY, 100000);
        item.setReturnedAt(Instant.parse("2026-12-10T03:00:00Z"));
        given(item);

        assertThatThrownBy(() -> service.returnItems(List.of(new ReturnItemRequest(1L, ItemCondition.GOOD))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void returnUnknownItemIsNotFound() {
        when(loanItems.findAllByIdForUpdate(any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.returnItems(List.of(new ReturnItemRequest(99L, ItemCondition.GOOD))))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void returnDuplicateItemIsRejected() {
        assertThatThrownBy(() -> service.returnItems(List.of(new ReturnItemRequest(1L, ItemCondition.GOOD),
                new ReturnItemRequest(1L, ItemCondition.LOST)))).isInstanceOf(BusinessException.class);
    }

    @Test
    void lookupEstimatesOverdueFine() {
        LoanItem item = item(1, TODAY.minusDays(3), 100000);
        when(loanItems.findOpenByBarcode("BC1")).thenReturn(Optional.of(item));
        when(loanItems.findByLoanIds(List.of(100L))).thenReturn(List.of(item));

        ReturnLookupResponse res = service.lookup(" BC1 ");

        assertThat(res.overdueDays()).isEqualTo(3);
        assertThat(res.estimatedFine()).isEqualTo(15000);
        assertThat(res.reader().cardNumber()).isEqualTo("DG000007");
        assertThat(res.loan().items()).hasSize(1);
        assertThat(res.loanItem().copyBarcode()).isEqualTo("BC1");
    }

    @Test
    void lookupNotOverdueEstimatesZero() {
        LoanItem item = item(1, TODAY, 100000);
        when(loanItems.findOpenByBarcode("BC1")).thenReturn(Optional.of(item));
        when(loanItems.findByLoanIds(any())).thenReturn(List.of(item));

        ReturnLookupResponse res = service.lookup("BC1");

        assertThat(res.overdueDays()).isZero();
        assertThat(res.estimatedFine()).isZero();
    }

    @Test
    void lookupWithoutOpenLoanIsNotFound() {
        when(loanItems.findOpenByBarcode("BC1")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.lookup("BC1")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void returnDamagedOrLostWithZeroPriceCreatesNoFine() {
        assertThat(giveBack(item(1, TODAY, 0), ItemCondition.DAMAGED).fines()).isEmpty();
        assertThat(giveBack(item(2, TODAY, 0), ItemCondition.LOST).fines()).isEmpty();
    }

    @Test
    void returnLostFinesFullPrice() {
        ReturnResponse res = giveBack(item(1, TODAY, 80000), ItemCondition.LOST);

        assertThat(res.fines()).hasSize(1);
        assertThat(res.fines().get(0).reason()).isEqualTo(FineReason.LOST);
        assertThat(res.fines().get(0).amount()).isEqualTo(80000);
    }

    private static Reservation waiting() {
        Book book = new Book();
        book.setId(10L);
        book.setTitle("Clean Code");
        Reader reader = new Reader();
        reader.setId(9L);
        reader.setKeycloakUserId("kc-9");
        Reservation r = new Reservation();
        r.setBook(book);
        r.setReader(reader);
        r.setStatus(ReservationStatus.WAITING);
        return r;
    }
}
