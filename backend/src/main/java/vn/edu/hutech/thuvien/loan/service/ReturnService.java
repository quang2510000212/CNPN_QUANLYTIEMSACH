package vn.edu.hutech.thuvien.loan.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.ItemCondition;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.web.ReturnItemRequest;

/** Trả sách: tính phạt trễ hạn/hư hỏng/mất và chuyển bản sao cho người đặt trước hoặc về kho. */
@Service
public class ReturnService {

    private final LoanItemRepository loanItems;
    private final FineRepository fines;
    private final LoanRulesService loanRules;
    private final ReservationQueueService queue;
    private final Clock clock;

    public ReturnService(LoanItemRepository loanItems, FineRepository fines, LoanRulesService loanRules,
                         ReservationQueueService queue, Clock clock) {
        this.loanItems = loanItems;
        this.fines = fines;
        this.loanRules = loanRules;
        this.queue = queue;
        this.clock = clock;
    }

    /** Tra cứu lượt mượn đang mở theo mã vạch; 404 nếu bản sao không có lượt mượn mở. */
    @Transactional(readOnly = true)
    public ReturnLookupResponse lookup(String barcode) {
        String code = barcode == null ? "" : barcode.trim();
        LoanItem item = loanItems.findOpenByBarcode(code)
                .orElseThrow(() -> new NotFoundException("Không có lượt mượn đang mở cho mã vạch " + code));
        LoanRules rules = loanRules.current();
        long overdueDays = overdueDays(item, today());
        List<LoanItem> siblings = loanItems.findByLoanIds(List.of(item.getLoan().getId()));
        return new ReturnLookupResponse(LoanItemResponse.from(item), LoanResponse.of(item.getLoan(), siblings),
                ReaderRef.of(item.getLoan().getReader()), overdueDays, overdueDays * rules.getFinePerDay());
    }

    /** Ghi nhận trả sách; mọi dòng hợp lệ mới được xử lý (lỗi ở một dòng thì hủy cả lượt). */
    @Audited(action = "RETURN", entityType = "LOAN_ITEM")
    @Transactional
    public ReturnResponse returnItems(List<ReturnItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessException("Cần ít nhất một cuốn sách để trả");
        }
        Set<Long> ids = new HashSet<>();
        for (ReturnItemRequest r : requests) {
            if (!ids.add(r.loanItemId())) {
                throw new BusinessException("Lượt mượn " + r.loanItemId() + " bị trùng trong yêu cầu trả");
            }
        }
        Map<Long, LoanItem> found = loanItems.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(LoanItem::getId, Function.identity()));
        for (ReturnItemRequest r : requests) {
            LoanItem item = found.get(r.loanItemId());
            if (item == null) {
                throw new NotFoundException("Không tìm thấy lượt mượn " + r.loanItemId());
            }
            if (item.getReturnedAt() != null) {
                throw new BusinessException("Sách " + item.getCopy().getBarcode() + " đã được trả trước đó");
            }
        }

        LoanRules rules = loanRules.current();
        Instant now = clock.instant();
        LocalDate today = today();
        List<LoanItem> returned = new ArrayList<>();
        List<Fine> created = new ArrayList<>();
        for (ReturnItemRequest r : requests) {
            LoanItem item = found.get(r.loanItemId());
            item.setReturnedAt(now);
            item.setCondition(r.condition());
            created.addAll(buildFines(item, r.condition(), rules, today, now));
            updateCopy(item.getCopy(), r.condition());
            returned.add(item);
        }
        loanItems.saveAll(returned);
        fines.saveAll(created);
        return new ReturnResponse(returned.stream().map(LoanItemResponse::from).toList(),
                created.stream().map(FineResponse::from).toList());
    }

    /** Số ngày trễ (0 nếu đúng hạn hoặc chưa đến hạn). */
    static long overdueDays(LoanItem item, LocalDate today) {
        return Math.max(0, ChronoUnit.DAYS.between(item.getDueDate(), today));
    }

    private List<Fine> buildFines(LoanItem item, ItemCondition condition, LoanRules rules, LocalDate today,
                                  Instant now) {
        List<Fine> result = new ArrayList<>();
        long overdue = overdueDays(item, today) * rules.getFinePerDay();
        if (overdue > 0) {
            result.add(fine(item, FineReason.OVERDUE, overdue, now));
        }
        Book book = item.getCopy().getBook();
        if (condition == ItemCondition.DAMAGED) {
            addIfPositive(result, fine(item, FineReason.DAMAGED, scaled(book.getPrice(), rules.getDamageFineRate()), now));
        } else if (condition == ItemCondition.LOST) {
            addIfPositive(result, fine(item, FineReason.LOST, scaled(book.getPrice(), rules.getLostFineRate()), now));
        }
        return result;
    }

    private void updateCopy(BookCopy copy, ItemCondition condition) {
        switch (condition) {
            case GOOD -> queue.releaseCopy(copy);
            case DAMAGED -> copy.setStatus(CopyStatus.DAMAGED);
            case LOST -> copy.setStatus(CopyStatus.LOST);
        }
    }

    private static void addIfPositive(List<Fine> list, Fine fine) {
        if (fine.getAmount() > 0) {
            list.add(fine);
        }
    }

    /** price × rate, làm tròn VND. */
    private static long scaled(long price, BigDecimal rate) {
        return BigDecimal.valueOf(price).multiply(rate).setScale(0, RoundingMode.HALF_UP).longValue();
    }

    private static Fine fine(LoanItem item, FineReason reason, long amount, Instant now) {
        Fine fine = new Fine();
        fine.setReader(item.getLoan().getReader());
        fine.setLoanItem(item);
        fine.setReason(reason);
        fine.setAmount(amount);
        fine.setStatus(FineStatus.UNPAID);
        fine.setCreatedAt(now);
        return fine;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
