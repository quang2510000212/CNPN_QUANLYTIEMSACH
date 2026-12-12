package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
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

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanRulesRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
class MyLoanServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    /** 2026-12-12 10:00 giờ Việt Nam. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"), ZONE);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

    @Mock
    LoanItemRepository loanItems;
    @Mock
    FineRepository fines;
    @Mock
    LoanRulesRepository loanRules;
    @Mock
    ReservationRepository reservations;

    MyLoanService service;

    @BeforeEach
    void setUp() {
        service = new MyLoanService(loanItems, fines, loanRules, reservations, CLOCK);
    }

    private static LoanItem item(long id, long bookId, LocalDate due, int renewCount, Instant returnedAt) {
        Book book = new Book();
        book.setId(bookId);
        book.setTitle("Sách " + bookId);
        BookCopy copy = new BookCopy();
        copy.setId(id * 10);
        copy.setBarcode("BC" + id);
        copy.setBook(book);
        Loan loan = new Loan();
        loan.setId(id + 100);
        loan.setCreatedAt(Instant.parse("2026-11-28T01:00:00Z"));
        LoanItem item = new LoanItem();
        item.setId(id);
        item.setLoan(loan);
        item.setCopy(copy);
        item.setDueDate(due);
        item.setRenewCount(renewCount);
        item.setReturnedAt(returnedAt);
        return item;
    }

    private static LoanRules rules(int maxRenewals) {
        LoanRules r = new LoanRules();
        r.setId(1);
        r.setMaxRenewals(maxRenewals);
        return r;
    }

    private void stubActive(List<LoanItem> items, int maxRenewals, List<Long> waitingBookIds) {
        when(loanItems.findActiveByReaderId(7L)).thenReturn(items);
        when(loanRules.findById(1)).thenReturn(Optional.of(rules(maxRenewals)));
        when(reservations.findBookIdsWithStatus(
                items.stream().map(i -> i.getCopy().getBook().getId()).distinct().toList(),
                ReservationStatus.WAITING)).thenReturn(waitingBookIds);
    }

    @Test
    void activeLoanWithDaysLeftAndRenewable() {
        stubActive(List.of(item(1, 5, TODAY.plusDays(3), 0, null)), 1, List.of());

        MyLoanResponse r = service.loans(7L, MyLoanStatus.ACTIVE).get(0);

        assertThat(r.loanItemId()).isEqualTo(1L);
        assertThat(r.loanId()).isEqualTo(101L);
        assertThat(r.book().title()).isEqualTo("Sách 5");
        assertThat(r.book().coverUrl()).isNull();
        assertThat(r.copyBarcode()).isEqualTo("BC1");
        assertThat(r.borrowedAt()).isEqualTo(Instant.parse("2026-11-28T01:00:00Z"));
        assertThat(r.daysLeft()).isEqualTo(3);
        assertThat(r.overdue()).isFalse();
        assertThat(r.canRenew()).isTrue();
        assertThat(r.returnedAt()).isNull();
    }

    @Test
    void overdueLoanHasNegativeDaysLeftAndCannotRenew() {
        stubActive(List.of(item(1, 5, TODAY.minusDays(2), 0, null)), 1, List.of());

        MyLoanResponse r = service.loans(7L, MyLoanStatus.ACTIVE).get(0);

        assertThat(r.daysLeft()).isEqualTo(-2);
        assertThat(r.overdue()).isTrue();
        assertThat(r.canRenew()).isFalse();
    }

    @Test
    void dueTodayIsNotOverdueAndStillRenewable() {
        stubActive(List.of(item(1, 5, TODAY, 0, null)), 1, List.of());

        MyLoanResponse r = service.loans(7L, MyLoanStatus.ACTIVE).get(0);

        assertThat(r.daysLeft()).isZero();
        assertThat(r.overdue()).isFalse();
        assertThat(r.canRenew()).isTrue();
    }

    @Test
    void cannotRenewWhenRenewalsExhausted() {
        stubActive(List.of(item(1, 5, TODAY.plusDays(3), 1, null)), 1, List.of());
        assertThat(service.loans(7L, MyLoanStatus.ACTIVE).get(0).canRenew()).isFalse();
    }

    @Test
    void cannotRenewWhenSomeoneIsWaitingForTheBook() {
        stubActive(List.of(item(1, 5, TODAY.plusDays(3), 0, null), item(2, 6, TODAY.plusDays(3), 0, null)),
                1, List.of(6L));

        List<MyLoanResponse> result = service.loans(7L, MyLoanStatus.ACTIVE);

        assertThat(result.get(0).canRenew()).isTrue();
        assertThat(result.get(1).canRenew()).isFalse();
    }

    @Test
    void daysLeftUsesVietnamTimeZone() {
        // 2026-12-11 18:00 UTC = 2026-12-12 01:00 giờ Việt Nam -> hôm nay là 12/12
        MyLoanService lateService = new MyLoanService(loanItems, fines, loanRules, reservations,
                Clock.fixed(Instant.parse("2026-12-11T18:00:00Z"), ZoneId.of("UTC")));
        stubActive(List.of(item(1, 5, TODAY.plusDays(1), 0, null)), 1, List.of());

        assertThat(lateService.loans(7L, MyLoanStatus.ACTIVE).get(0).daysLeft()).isEqualTo(1);
    }

    @Test
    void returnedLoanHasNoDaysLeftAndCannotRenew() {
        Instant returned = Instant.parse("2026-12-01T02:00:00Z");
        when(loanItems.findReturnedByReaderId(7L))
                .thenReturn(List.of(item(3, 5, TODAY.minusDays(5), 0, returned)));

        List<MyLoanResponse> result = service.loans(7L, MyLoanStatus.RETURNED);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).returnedAt()).isEqualTo(returned);
        assertThat(result.get(0).daysLeft()).isNull();
        assertThat(result.get(0).overdue()).isFalse();
        assertThat(result.get(0).canRenew()).isFalse();
        verifyNoInteractions(reservations, loanRules);
    }

    @Test
    void withoutStatusReturnsActiveThenReturned() {
        stubActive(List.of(item(1, 5, TODAY.plusDays(3), 0, null)), 1, List.of());
        when(loanItems.findReturnedByReaderId(7L))
                .thenReturn(List.of(item(3, 5, TODAY.minusDays(5), 0, Instant.parse("2026-12-01T02:00:00Z"))));

        List<MyLoanResponse> result = service.loans(7L, null);

        assertThat(result).extracting(MyLoanResponse::loanItemId).containsExactly(1L, 3L);
    }

    @Test
    void noActiveLoansSkipsRulesAndReservationQueries() {
        when(loanItems.findActiveByReaderId(7L)).thenReturn(List.of());

        assertThat(service.loans(7L, MyLoanStatus.ACTIVE)).isEmpty();
        verifyNoInteractions(reservations, loanRules);
    }

    @Test
    void canRenewRuleIsAllConditionsCombined() {
        LoanItem ok = item(1, 5, TODAY.plusDays(1), 0, null);
        assertThat(MyLoanService.canRenew(ok, TODAY, 1, false)).isTrue();
        assertThat(MyLoanService.canRenew(ok, TODAY, 0, false)).isFalse();
        assertThat(MyLoanService.canRenew(ok, TODAY, 1, true)).isFalse();
        assertThat(MyLoanService.canRenew(item(1, 5, TODAY.minusDays(1), 0, null), TODAY, 1, false)).isFalse();
        assertThat(MyLoanService.canRenew(item(1, 5, TODAY, 0, Instant.now()), TODAY, 1, false)).isFalse();
    }

    @Test
    void finesAreMappedWithReaderAndBookTitle() {
        Reader reader = new Reader();
        reader.setId(7L);
        reader.setFullName("Độc Giả");
        reader.setCardNumber("DG000007");
        Fine withItem = new Fine();
        withItem.setId(1L);
        withItem.setReader(reader);
        withItem.setLoanItem(item(3, 5, TODAY.minusDays(5), 0, Instant.parse("2026-12-01T02:00:00Z")));
        withItem.setAmount(25000);
        withItem.setReason(FineReason.OVERDUE);
        withItem.setStatus(FineStatus.UNPAID);
        Fine withoutItem = new Fine();
        withoutItem.setId(2L);
        withoutItem.setReader(reader);
        withoutItem.setAmount(1000);
        withoutItem.setReason(FineReason.DAMAGED);
        withoutItem.setStatus(FineStatus.PAID);
        when(fines.findByReaderIdWithDetails(7L)).thenReturn(List.of(withItem, withoutItem));

        List<FineResponse> result = service.fines(7L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).reader().cardNumber()).isEqualTo("DG000007");
        assertThat(result.get(0).loanItemId()).isEqualTo(3L);
        assertThat(result.get(0).bookTitle()).isEqualTo("Sách 5");
        assertThat(result.get(0).amount()).isEqualTo(25000);
        assertThat(result.get(1).loanItemId()).isNull();
        assertThat(result.get(1).bookTitle()).isNull();
        assertThat(result.get(1).status()).isEqualTo(FineStatus.PAID);
    }

    private void stubRenew(LoanItem item, int maxRenewals, List<Long> waitingBookIds) {
        when(loanItems.findOwnedById(item.getId(), 7L)).thenReturn(Optional.of(item));
        LoanRules r = rules(maxRenewals);
        r.setLoanDays(14);
        when(loanRules.findById(1)).thenReturn(Optional.of(r));
        when(reservations.findBookIdsWithStatus(List.of(item.getCopy().getBook().getId()), ReservationStatus.WAITING))
                .thenReturn(waitingBookIds);
    }

    @Test
    void renewExtendsDueDateByLoanDays() {
        LoanItem item = item(1, 5, TODAY.plusDays(2), 0, null);
        stubRenew(item, 1, List.of());

        MyLoanResponse r = service.renew(1L, 7L);

        assertThat(item.getDueDate()).isEqualTo(TODAY.plusDays(16));
        assertThat(item.getRenewCount()).isEqualTo(1);
        assertThat(r.dueDate()).isEqualTo(TODAY.plusDays(16));
        assertThat(r.renewCount()).isEqualTo(1);
        assertThat(r.canRenew()).isFalse();
    }

    @Test
    void renewOnDueDateIsAllowed() {
        LoanItem item = item(1, 5, TODAY, 0, null);
        stubRenew(item, 2, List.of());

        MyLoanResponse r = service.renew(1L, 7L);

        assertThat(r.dueDate()).isEqualTo(TODAY.plusDays(14));
        assertThat(r.canRenew()).isTrue();
    }

    @Test
    void renewNotMineIsNotFound() {
        when(loanItems.findOwnedById(1L, 7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.renew(1L, 7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void renewOverdueIsRejected() {
        LoanItem item = item(1, 5, TODAY.minusDays(1), 0, null);
        stubRenew(item, 1, List.of());
        assertThatThrownBy(() -> service.renew(1L, 7L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("quá hạn");
        assertThat(item.getRenewCount()).isZero();
    }

    @Test
    void renewBeyondLimitIsRejected() {
        LoanItem item = item(1, 5, TODAY.plusDays(2), 1, null);
        stubRenew(item, 1, List.of());
        assertThatThrownBy(() -> service.renew(1L, 7L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("tối đa");
    }

    @Test
    void renewWithWaitingReservationIsRejected() {
        LoanItem item = item(1, 5, TODAY.plusDays(2), 0, null);
        stubRenew(item, 1, List.of(5L));
        assertThatThrownBy(() -> service.renew(1L, 7L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("đặt trước");
    }

    @Test
    void renewAlreadyReturnedIsRejected() {
        LoanItem item = item(1, 5, TODAY.plusDays(2), 0, Instant.parse("2026-12-10T03:00:00Z"));
        when(loanItems.findOwnedById(1L, 7L)).thenReturn(Optional.of(item));
        assertThatThrownBy(() -> service.renew(1L, 7L)).isInstanceOf(BusinessException.class);
    }
}
