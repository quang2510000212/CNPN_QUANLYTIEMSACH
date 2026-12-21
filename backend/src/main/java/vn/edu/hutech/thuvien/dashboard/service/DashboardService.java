package vn.edu.hutech.thuvien.dashboard.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.BookLoanCount;
import vn.edu.hutech.thuvien.loan.repository.CategoryLoanCount;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.MonthlyCount;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

/** Số liệu tổng hợp cho dashboard (docs/api-contract.md mục 9); mọi số liệu lấy bằng query đếm/gom nhóm. */
@Service
public class DashboardService {

    static final int MAX_MONTHS = 60;
    static final int MAX_LIMIT = 50;

    /** Một điểm của biểu đồ lượt mượn theo tháng: month = "2026-01". */
    public record MonthCount(String month, long count) {
    }

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final LoanItemRepository loanItems;
    private final ReaderRepository readers;
    private final FineRepository fines;
    private final Clock clock;

    public DashboardService(BookRepository books, BookCopyRepository copies, LoanItemRepository loanItems,
                            ReaderRepository readers, FineRepository fines, Clock clock) {
        this.books = books;
        this.copies = copies;
        this.loanItems = loanItems;
        this.readers = readers;
        this.fines = fines;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        LocalDate today = LocalDate.now(clock);
        return new DashboardSummary(
                books.count(),
                copies.count(),
                loanItems.countOpen(),
                loanItems.countOpenOverdue(today),
                readers.countByStatusAndCardExpiryGreaterThanEqual(ReaderStatus.ACTIVE, today),
                fines.sumAmountByStatus(FineStatus.UNPAID));
    }

    /** Lượt mượn (số cuốn) của {@code months} tháng gần nhất kể cả tháng hiện tại; tháng không có lượt mượn = 0. */
    @Transactional(readOnly = true)
    public List<MonthCount> loansByMonth(int months) {
        if (months < 1 || months > MAX_MONTHS) {
            throw new BusinessException("Số tháng phải từ 1 đến " + MAX_MONTHS);
        }
        YearMonth last = YearMonth.now(clock);
        YearMonth first = last.minusMonths(months - 1L);
        Map<String, Long> counted = new HashMap<>();
        for (MonthlyCount row : loanItems.countByMonthSince(first.atDay(1).atStartOfDay(ClockConfig.ZONE).toInstant())) {
            counted.put(row.getMonth(), row.getCnt() == null ? 0L : row.getCnt());
        }
        List<MonthCount> result = new ArrayList<>();
        for (YearMonth m = first; !m.isAfter(last); m = m.plusMonths(1)) {
            result.add(new MonthCount(m.toString(), counted.getOrDefault(m.toString(), 0L)));
        }
        return result;
    }

    /** Các đầu sách được mượn nhiều nhất. */
    @Transactional(readOnly = true)
    public List<BookLoanCount> topBooks(int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException("Số sách phải từ 1 đến " + MAX_LIMIT);
        }
        return loanItems.findTopBorrowedBooks(PageRequest.of(0, limit));
    }

    /** Tỷ trọng lượt mượn theo thể loại. */
    @Transactional(readOnly = true)
    public List<CategoryLoanCount> categoryShare() {
        return loanItems.countByCategory();
    }
}
