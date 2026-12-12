package vn.edu.hutech.thuvien.reader.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReaderCount;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;
import vn.edu.hutech.thuvien.reader.web.ReaderRequest;
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;

/** Thủ thư quản lý độc giả và thẻ thư viện (docs/api-contract.md mục 6). */
@Service
public class ReaderManagementService {

    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    static final int MAX_PAGE_SIZE = 100;

    private final ReaderRepository readers;
    private final LoanItemRepository loanItems;
    private final FineRepository fines;

    public ReaderManagementService(ReaderRepository readers, LoanItemRepository loanItems, FineRepository fines) {
        this.readers = readers;
        this.loanItems = loanItems;
        this.fines = fines;
    }

    @Transactional(readOnly = true)
    public PageResponse<ReaderResponse> search(String keyword, ReaderType type, ReaderStatus status,
                                               int page, int size) {
        if (page < 0) {
            throw new BusinessException("Số trang phải từ 0 trở lên");
        }
        if (size < 1) {
            throw new BusinessException("Kích thước trang phải từ 1 trở lên");
        }
        PageRequest pageable = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE),
                Sort.by("cardNumber").and(Sort.by("id")));
        Page<Reader> result = readers.findAll(ReaderSpecifications.search(keyword, type, status), pageable);

        List<Long> ids = result.getContent().stream().map(Reader::getId).toList();
        Map<Long, Long> activeLoans = ids.isEmpty() ? Map.of() : toMap(loanItems.countActiveByReaderIds(ids));
        Map<Long, Long> unpaidFines = ids.isEmpty() ? Map.of()
                : toMap(fines.countByReaderIdsAndStatus(ids, FineStatus.UNPAID));
        return PageResponse.of(result, r -> ReaderResponse.from(r,
                activeLoans.getOrDefault(r.getId(), 0L), unpaidFines.getOrDefault(r.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public ReaderResponse get(Long id) {
        return toResponse(find(id));
    }

    @Audited(action = "CREATE", entityType = "READER")
    @Transactional
    public ReaderResponse create(ReaderRequest request) {
        String email = request.email().trim();
        if (readers.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email " + email + " đã được dùng cho độc giả khác");
        }
        requireNotExpired(request.cardExpiry());
        Reader reader = new Reader();
        reader.setCardNumber(ReaderService.CARD_PREFIX + String.format("%06d", readers.nextCardSequence()));
        reader.setStatus(ReaderStatus.ACTIVE);
        apply(reader, request, email);
        return toResponse(readers.save(reader));
    }

    @Audited(action = "UPDATE", entityType = "READER")
    @Transactional
    public ReaderResponse update(Long id, ReaderRequest request) {
        Reader reader = find(id);
        String email = request.email().trim();
        readers.findByEmailIgnoreCase(email).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new ConflictException("Email " + email + " đã được dùng cho độc giả khác");
            }
        });
        apply(reader, request, email);
        return toResponse(readers.save(reader));
    }

    /** Gia hạn thẻ thêm {months} tháng, tính từ hạn hiện tại; thẻ đã hết hạn thì tính từ hôm nay. */
    @Audited(action = "UPDATE", entityType = "READER")
    @Transactional
    public ReaderResponse extend(Long id, int months) {
        if (months < 1 || months > 48) {
            throw new BusinessException("Số tháng gia hạn phải từ 1 đến 48");
        }
        Reader reader = find(id);
        LocalDate today = LocalDate.now(ZONE);
        LocalDate base = reader.getCardExpiry() == null || reader.getCardExpiry().isBefore(today)
                ? today : reader.getCardExpiry();
        reader.setCardExpiry(base.plusMonths(months));
        return toResponse(readers.save(reader));
    }

    @Audited(action = "UPDATE", entityType = "READER")
    @Transactional
    public ReaderResponse lock(Long id, boolean locked) {
        Reader reader = find(id);
        reader.setStatus(locked ? ReaderStatus.LOCKED : ReaderStatus.ACTIVE);
        return toResponse(readers.save(reader));
    }

    private Reader find(Long id) {
        return readers.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy độc giả"));
    }

    private ReaderResponse toResponse(Reader reader) {
        long activeLoans = loanItems.countActiveByReaderId(reader.getId());
        long unpaidFines = fines.countByReaderIdAndStatus(reader.getId(), FineStatus.UNPAID);
        return ReaderResponse.from(reader, activeLoans, unpaidFines);
    }

    private static void apply(Reader reader, ReaderRequest request, String email) {
        reader.setFullName(request.fullName().trim());
        reader.setEmail(email);
        reader.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        reader.setType(request.type());
        reader.setCardExpiry(request.cardExpiry());
    }

    private static void requireNotExpired(LocalDate cardExpiry) {
        if (cardExpiry.isBefore(LocalDate.now(ZONE))) {
            throw new BusinessException("Hạn thẻ không được ở quá khứ");
        }
    }

    private static Map<Long, Long> toMap(Collection<ReaderCount> counts) {
        return counts.stream().collect(Collectors.toMap(ReaderCount::readerId, ReaderCount::count, Long::sum));
    }
}
