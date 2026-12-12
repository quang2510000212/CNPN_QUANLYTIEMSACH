package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.service.BookService;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanRulesRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;

/** Sách đang mượn, lịch sử mượn và khoản phạt của chính độc giả đăng nhập. */
@Service
public class MyLoanService {

    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int LOAN_RULES_ID = 1;

    private final LoanItemRepository loanItems;
    private final FineRepository fines;
    private final LoanRulesRepository loanRules;
    private final ReservationRepository reservations;
    private final Clock clock;

    @Autowired
    public MyLoanService(LoanItemRepository loanItems, FineRepository fines, LoanRulesRepository loanRules,
                         ReservationRepository reservations) {
        this(loanItems, fines, loanRules, reservations, Clock.system(ZONE));
    }

    MyLoanService(LoanItemRepository loanItems, FineRepository fines, LoanRulesRepository loanRules,
                  ReservationRepository reservations, Clock clock) {
        this.loanItems = loanItems;
        this.fines = fines;
        this.loanRules = loanRules;
        this.reservations = reservations;
        this.clock = clock;
    }

    /** status null = tất cả (đang mượn trước, rồi lịch sử đã trả). */
    @Transactional(readOnly = true)
    public List<MyLoanResponse> loans(Long readerId, MyLoanStatus status) {
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        List<MyLoanResponse> result = new ArrayList<>();
        if (status == null || status == MyLoanStatus.ACTIVE) {
            result.addAll(activeLoans(readerId, today));
        }
        if (status == null || status == MyLoanStatus.RETURNED) {
            loanItems.findReturnedByReaderId(readerId).forEach(item -> result.add(toResponse(item, today, false)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<FineResponse> fines(Long readerId) {
        return fines.findByReaderIdWithDetails(readerId).stream().map(FineResponse::from).toList();
    }

    private List<MyLoanResponse> activeLoans(Long readerId, LocalDate today) {
        List<LoanItem> items = loanItems.findActiveByReaderId(readerId);
        if (items.isEmpty()) {
            return List.of();
        }
        int maxRenewals = loanRules.findById(LOAN_RULES_ID).map(LoanRules::getMaxRenewals).orElse(0);
        List<Long> bookIds = items.stream().map(i -> i.getCopy().getBook().getId()).distinct().toList();
        Set<Long> booksWithWaiting = new HashSet<>(
                reservations.findBookIdsWithStatus(bookIds, ReservationStatus.WAITING));
        return items.stream()
                .map(item -> toResponse(item, today,
                        canRenew(item, today, maxRenewals, booksWithWaiting.contains(item.getCopy().getBook().getId()))))
                .toList();
    }

    /** Chưa quá hạn, chưa hết số lần gia hạn và không có người đang chờ đặt trước sách này. */
    static boolean canRenew(LoanItem item, LocalDate today, int maxRenewals, boolean hasWaitingReservation) {
        return item.getReturnedAt() == null
                && !item.getDueDate().isBefore(today)
                && item.getRenewCount() < maxRenewals
                && !hasWaitingReservation;
    }

    private static MyLoanResponse toResponse(LoanItem item, LocalDate today, boolean canRenew) {
        boolean returned = item.getReturnedAt() != null;
        Integer daysLeft = returned ? null : (int) ChronoUnit.DAYS.between(today, item.getDueDate());
        boolean overdue = !returned && item.getDueDate().isBefore(today);
        Book book = item.getCopy().getBook();
        return new MyLoanResponse(item.getId(), item.getLoan().getId(),
                new MyLoanResponse.BookInfo(book.getId(), book.getTitle(), BookService.coverUrl(book.getCoverFilename())),
                item.getCopy().getBarcode(), item.getLoan().getCreatedAt(), item.getDueDate(),
                item.getReturnedAt(), daysLeft, overdue, item.getRenewCount(), canRenew);
    }
}
