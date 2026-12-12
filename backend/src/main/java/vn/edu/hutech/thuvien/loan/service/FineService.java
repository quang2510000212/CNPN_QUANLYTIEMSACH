package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;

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
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;

/** Quản lý khoản phạt: tra cứu, thu tiền và biên nhận PDF. */
@Service
public class FineService {

    private static final int MAX_PAGE_SIZE = 100;

    /** Biên nhận PDF kèm tên file gợi ý. */
    public record Receipt(String filename, byte[] content) {
    }

    private final FineRepository fines;
    private final FineReceiptRenderer renderer;
    private final Clock clock;

    public FineService(FineRepository fines, FineReceiptRenderer renderer, Clock clock) {
        this.fines = fines;
        this.renderer = renderer;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<FineResponse> search(FineStatus status, Long readerId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Fine> result = fines.findAll(FineSpecifications.search(status, readerId), pageable);
        return PageResponse.of(result, FineResponse::from);
    }

    /** Thu tiền phạt; 409 nếu khoản phạt đã được thu. */
    @Audited(action = "PAY", entityType = "FINE")
    @Transactional
    public FineResponse pay(Long id, String collectedBy) {
        Fine fine = fines.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Không tìm thấy khoản phạt"));
        if (fine.getStatus() == FineStatus.PAID) {
            throw new ConflictException("Khoản phạt này đã được thu tiền");
        }
        fine.setStatus(FineStatus.PAID);
        fine.setPaidAt(clock.instant());
        fine.setCollectedBy(collectedBy);
        fines.save(fine);
        return FineResponse.from(fine);
    }

    /** Biên nhận PDF; chỉ có khi khoản phạt đã thu (400 nếu chưa). */
    @Transactional(readOnly = true)
    public Receipt receipt(Long id) {
        Fine fine = fines.findByIdWithDetails(id).orElseThrow(() -> new NotFoundException("Không tìm thấy khoản phạt"));
        if (fine.getStatus() != FineStatus.PAID) {
            throw new BusinessException("Khoản phạt chưa được thu tiền nên chưa có biên nhận");
        }
        return new Receipt("bien-nhan-" + FineReceiptRenderer.receiptNumber(fine) + ".pdf", renderer.render(fine));
    }
}
