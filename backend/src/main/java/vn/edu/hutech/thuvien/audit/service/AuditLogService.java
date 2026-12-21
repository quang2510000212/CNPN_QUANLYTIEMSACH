package vn.edu.hutech.thuvien.audit.service;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.entity.AuditLog;
import vn.edu.hutech.thuvien.audit.repository.AuditLogRepository;
import vn.edu.hutech.thuvien.audit.web.AuditLogResponse;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.web.PageResponse;

/** Tra cứu nhật ký hoạt động, mới nhất trước. */
@Service
public class AuditLogService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogs;

    public AuditLogService(AuditLogRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    /**
     * Lọc theo username (chứa, không phân biệt hoa thường), action (đúng), khoảng thời gian.
     * from/to nhận ISO-8601 đầy đủ (2026-12-14T09:00:00Z) hoặc chỉ ngày (2026-12-14: tính trọn ngày).
     */
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(String username, String action, String from, String to,
                                                 int page, int size) {
        Instant fromInstant = parse(from, false);
        Instant toInstant = parse(to, true);

        Specification<AuditLog> spec = (root, query, cb) -> cb.conjunction();
        if (username != null && !username.isBlank()) {
            String pattern = "%" + username.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("username")), pattern));
        }
        if (action != null && !action.isBlank()) {
            String code = action.trim().toUpperCase();
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), code));
        }
        if (fromInstant != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), fromInstant));
        }
        if (toInstant != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<Instant>get("createdAt"), toInstant));
        }

        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        return PageResponse.of(auditLogs.findAll(spec, pageable), AuditLogResponse::from);
    }

    static Instant parse(String value, boolean endOfRange) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        try {
            if (text.length() <= 10) {
                LocalDate date = LocalDate.parse(text);
                ZoneId zone = ZoneId.systemDefault();
                return endOfRange
                        ? date.plusDays(1).atStartOfDay(zone).toInstant().minusNanos(1)
                        : date.atStartOfDay(zone).toInstant();
            }
            return Instant.parse(text);
        } catch (DateTimeException e) {
            throw new BusinessException("Thời gian không hợp lệ: " + value + " (dùng yyyy-MM-dd hoặc ISO-8601)");
        }
    }
}
