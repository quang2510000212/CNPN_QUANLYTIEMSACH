package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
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
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;

/** Lập phiếu mượn: kiểm tra điều kiện độc giả, bản sao sẵn sàng và tra cứu phiếu mượn. */
@Service
public class LoanService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ReaderRepository readers;
    private final LoanRepository loans;
    private final LoanItemRepository loanItems;
    private final BookCopyRepository copies;
    private final FineRepository fines;
    private final ReservationRepository reservations;
    private final LoanRulesService loanRules;
    private final Clock clock;

    public LoanService(ReaderRepository readers, LoanRepository loans, LoanItemRepository loanItems,
                       BookCopyRepository copies, FineRepository fines, ReservationRepository reservations,
                       LoanRulesService loanRules, Clock clock) {
        this.readers = readers;
        this.loans = loans;
        this.loanItems = loanItems;
        this.copies = copies;
        this.fines = fines;
        this.reservations = reservations;
        this.loanRules = loanRules;
        this.clock = clock;
    }

    /** Điều kiện mượn của độc giả theo mã thẻ. */
    @Transactional(readOnly = true)
    public LoanCheckResponse check(String cardNumber) {
        Reader reader = readers.findByCardNumber(cardNumber == null ? "" : cardNumber.trim())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy độc giả với mã thẻ này"));
        Eligibility e = evaluate(reader, loanRules.current(), today());
        return new LoanCheckResponse(ReaderResponse.from(reader, e.activeLoans(), e.unpaidFines()),
                e.reasons().isEmpty(), e.reasons(), e.activeLoans(), e.maxBooks(), e.unpaidFines());
    }

    /** Lập phiếu mượn cho độc giả; mọi bản sao phải sẵn sàng, nếu không toàn bộ phiếu bị từ chối. */
    @Audited(action = "BORROW", entityType = "LOAN")
    @Transactional
    public LoanResponse create(String username, Long readerId, List<String> barcodes) {
        List<String> codes = normalize(barcodes);
        Reader reader = readers.findById(readerId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy độc giả"));
        LoanRules rules = loanRules.current();
        LocalDate today = today();

        Eligibility e = evaluate(reader, rules, today);
        if (!e.reasons().isEmpty()) {
            throw new BusinessException("Độc giả không đủ điều kiện mượn: " + String.join("; ", e.reasons()));
        }
        if (e.activeLoans() + codes.size() > e.maxBooks()) {
            throw new BusinessException("Vượt số sách được mượn: đang mượn " + e.activeLoans() + ", mượn thêm "
                    + codes.size() + ", tối đa " + e.maxBooks());
        }

        Map<String, BookCopy> byBarcode = copies.findAllByBarcodeForUpdate(codes).stream()
                .collect(Collectors.toMap(BookCopy::getBarcode, Function.identity()));
        List<String> missing = codes.stream().filter(c -> !byBarcode.containsKey(c)).toList();
        if (!missing.isEmpty()) {
            throw new BusinessException("Không tìm thấy bản sao với mã vạch: " + String.join(", ", missing));
        }

        List<Reservation> toFulfil = new ArrayList<>();
        for (String code : codes) {
            Reservation held = checkBorrowable(byBarcode.get(code), reader);
            if (held != null) {
                toFulfil.add(held);
            }
        }

        Loan loan = new Loan();
        loan.setReader(reader);
        loan.setCreatedBy(username);
        loan.setCreatedAt(clock.instant());
        loans.save(loan);

        LocalDate dueDate = today.plusDays(rules.getLoanDays());
        List<LoanItem> items = new ArrayList<>();
        for (String code : codes) {
            BookCopy copy = byBarcode.get(code);
            LoanItem item = new LoanItem();
            item.setLoan(loan);
            item.setCopy(copy);
            item.setDueDate(dueDate);
            items.add(item);
            copy.setStatus(CopyStatus.BORROWED);
        }
        loanItems.saveAll(items);
        copies.saveAll(byBarcode.values());
        toFulfil.forEach(r -> r.setStatus(ReservationStatus.FULFILLED));
        reservations.saveAll(toFulfil);
        return LoanResponse.of(loan, items);
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> search(Long readerId, MyLoanStatus status, boolean overdue, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Loan> result = loans.findAll(LoanSpecifications.search(readerId, status, overdue, today()), pageable);
        Map<Long, List<LoanItem>> itemsByLoan = itemsByLoan(result.getContent());
        return PageResponse.of(result, loan -> LoanResponse.of(loan, itemsByLoan.getOrDefault(loan.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public LoanResponse get(Long id) {
        Loan loan = loans.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy phiếu mượn"));
        return LoanResponse.of(loan, loanItems.findByLoanIds(List.of(id)));
    }

    private Map<Long, List<LoanItem>> itemsByLoan(List<Loan> page) {
        if (page.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = page.stream().map(Loan::getId).toList();
        return loanItems.findByLoanIds(ids).stream()
                .collect(Collectors.groupingBy(i -> i.getLoan().getId(), LinkedHashMap::new, Collectors.toList()));
    }

    /**
     * Bản sao phải AVAILABLE, hoặc RESERVED và đang giữ (READY) đúng cho độc giả này.
     * Trả về đặt trước cần chuyển FULFILLED (null nếu bản sao AVAILABLE).
     */
    private Reservation checkBorrowable(BookCopy copy, Reader reader) {
        String code = copy.getBarcode();
        CopyStatus status = copy.getStatus();
        if (status == CopyStatus.AVAILABLE) {
            return null;
        }
        if (status == CopyStatus.RESERVED) {
            return reservations.findFirstByBookIdAndReaderIdAndStatus(copy.getBook().getId(), reader.getId(),
                            ReservationStatus.READY)
                    .orElseThrow(() -> new BusinessException(
                            "Bản sao " + code + " đang được giữ cho độc giả đã đặt trước"));
        }
        String reason = switch (status) {
            case BORROWED -> "đang được mượn";
            case DAMAGED -> "bị hư hỏng";
            case LOST -> "đã mất";
            default -> "không sẵn sàng";
        };
        throw new BusinessException("Bản sao " + code + " " + reason + ", không thể cho mượn");
    }

    private Eligibility evaluate(Reader reader, LoanRules rules, LocalDate today) {
        long active = loanItems.countActiveByReaderId(reader.getId());
        long unpaid = fines.countByReaderIdAndStatus(reader.getId(), FineStatus.UNPAID);
        int max = reader.getType() == ReaderType.LECTURER ? rules.getMaxBooksLecturer() : rules.getMaxBooksStudent();
        List<String> reasons = new ArrayList<>();
        if (reader.getStatus() == ReaderStatus.LOCKED) {
            reasons.add("Thẻ thư viện đang bị khóa");
        }
        if (reader.getCardExpiry() != null && reader.getCardExpiry().isBefore(today)) {
            reasons.add("Thẻ thư viện đã hết hạn ngày " + reader.getCardExpiry());
        }
        if (active >= max) {
            reasons.add("Đã đạt số sách mượn tối đa (" + active + "/" + max + ")");
        }
        if (unpaid > 0) {
            reasons.add("Còn " + unpaid + " khoản phạt chưa đóng");
        }
        return new Eligibility(reasons, active, max, unpaid);
    }

    /** Cắt khoảng trắng, bỏ mã rỗng, từ chối mã trùng. */
    private static List<String> normalize(List<String> barcodes) {
        if (barcodes == null || barcodes.isEmpty()) {
            throw new BusinessException("Phiếu mượn phải có ít nhất một bản sao");
        }
        List<String> codes = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String raw : barcodes) {
            String code = raw == null ? "" : raw.trim();
            if (code.isEmpty()) {
                throw new BusinessException("Mã vạch không được để trống");
            }
            if (!seen.add(code)) {
                throw new BusinessException("Mã vạch " + code + " bị trùng trong phiếu mượn");
            }
            codes.add(code);
        }
        return codes;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private record Eligibility(List<String> reasons, long activeLoans, int maxBooks, long unpaidFines) {
    }
}
