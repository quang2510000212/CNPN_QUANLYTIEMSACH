package vn.edu.hutech.thuvien.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.dashboard.service.DashboardService;
import vn.edu.hutech.thuvien.dashboard.service.DashboardService.MonthCount;
import vn.edu.hutech.thuvien.dashboard.service.DashboardSummary;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.BookLoanCount;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.MonthlyCount;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    BookRepository books;
    @Mock
    BookCopyRepository copies;
    @Mock
    LoanItemRepository loanItems;
    @Mock
    ReaderRepository readers;
    @Mock
    FineRepository fines;

    DashboardService service;

    @BeforeEach
    void setUp() {
        service = new DashboardService(books, copies, loanItems, readers, fines, CLOCK);
    }

    private static MonthlyCount month(String month, long count) {
        return new MonthlyCount() {
            @Override
            public String getMonth() {
                return month;
            }

            @Override
            public Long getCnt() {
                return count;
            }
        };
    }

    @Test
    void summaryCombinesCounts() {
        LocalDate today = LocalDate.of(2026, 12, 12);
        when(books.count()).thenReturn(40L);
        when(copies.count()).thenReturn(120L);
        when(loanItems.countOpen()).thenReturn(15L);
        when(loanItems.countOpenOverdue(today)).thenReturn(4L);
        when(readers.countByStatusAndCardExpiryGreaterThanEqual(ReaderStatus.ACTIVE, today)).thenReturn(33L);
        when(fines.sumAmountByStatus(FineStatus.UNPAID)).thenReturn(85000L);

        assertThat(service.summary()).isEqualTo(new DashboardSummary(40, 120, 15, 4, 33, 85000));
    }

    @Test
    void loansByMonthFillsMissingMonthsWithZero() {
        when(loanItems.countByMonthSince(any(Instant.class)))
                .thenReturn(List.of(month("2026-10", 7), month("2026-12", 3)));

        List<MonthCount> result = service.loansByMonth(12);

        assertThat(result).hasSize(12);
        assertThat(result.get(0)).isEqualTo(new MonthCount("2026-01", 0));
        assertThat(result.get(9)).isEqualTo(new MonthCount("2026-10", 7));
        assertThat(result.get(10)).isEqualTo(new MonthCount("2026-11", 0));
        assertThat(result.get(11)).isEqualTo(new MonthCount("2026-12", 3));
        ArgumentCaptor<Instant> from = ArgumentCaptor.forClass(Instant.class);
        verify(loanItems).countByMonthSince(from.capture());
        // 00:00 ngày 01/01/2026 giờ Việt Nam
        assertThat(from.getValue()).isEqualTo(Instant.parse("2025-12-31T17:00:00Z"));
    }

    @Test
    void loansByMonthCrossesYearBoundary() {
        when(loanItems.countByMonthSince(any(Instant.class))).thenReturn(List.of());
        List<MonthCount> result = service.loansByMonth(3);
        assertThat(result).extracting(MonthCount::month).containsExactly("2026-10", "2026-11", "2026-12");
    }

    @Test
    void topBooksPassesLimitAsPageSize() {
        when(loanItems.findTopBorrowedBooks(any(Pageable.class)))
                .thenReturn(List.of(new BookLoanCount(1L, "Clean Code", 9L)));
        assertThat(service.topBooks(5)).hasSize(1);
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(loanItems).findTopBorrowedBooks(page.capture());
        assertThat(page.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void rejectsOutOfRangeParameters() {
        assertThatThrownBy(() -> service.loansByMonth(0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.loansByMonth(61)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.topBooks(0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.topBooks(51)).isInstanceOf(BusinessException.class);
    }
}
