package vn.edu.hutech.thuvien.reader.service;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;

/** Hồ sơ độc giả: đồng bộ từ tài khoản Keycloak lần đăng nhập đầu và hồ sơ cá nhân. */
@Service
public class ReaderService {

    static final String CARD_PREFIX = "DG";
    static final String FALLBACK_EMAIL_DOMAIN = "@thuvien.local";

    private final ReaderRepository readers;
    private final LoanItemRepository loanItems;
    private final FineRepository fines;

    public ReaderService(ReaderRepository readers, LoanItemRepository loanItems, FineRepository fines) {
        this.readers = readers;
        this.loanItems = loanItems;
        this.fines = fines;
    }

    /**
     * Tìm hồ sơ độc giả của người dùng Keycloak: theo keycloak_user_id, rồi theo email
     * (liên kết keycloak_user_id), cuối cùng tạo mới.
     */
    @Transactional
    public Reader syncReader(String keycloakUserId, String email, String fullName, String username) {
        Optional<Reader> byKeycloakId = readers.findByKeycloakUserId(keycloakUserId);
        if (byKeycloakId.isPresent()) {
            return byKeycloakId.get();
        }

        String mail = (email == null || email.isBlank()) ? username + FALLBACK_EMAIL_DOMAIN : email.trim();
        Optional<Reader> byEmail = readers.findByEmailIgnoreCase(mail);
        if (byEmail.isPresent()) {
            Reader existing = byEmail.get();
            if (existing.getKeycloakUserId() != null) {
                throw new ConflictException("Email đã được liên kết với một tài khoản khác");
            }
            existing.setKeycloakUserId(keycloakUserId);
            return readers.save(existing);
        }

        Reader created = new Reader();
        created.setCardNumber(CARD_PREFIX + String.format("%06d", readers.nextCardSequence()));
        created.setFullName(resolveFullName(fullName, username));
        created.setEmail(mail);
        created.setType(ReaderType.STUDENT);
        created.setCardExpiry(LocalDate.now().plusYears(1));
        created.setStatus(ReaderStatus.ACTIVE);
        created.setKeycloakUserId(keycloakUserId);
        return readers.save(created);
    }

    /** Hồ sơ độc giả của tài khoản không có role READER: chỉ tra cứu, không tự tạo. */
    @Transactional(readOnly = true)
    public Reader requireByKeycloakId(String keycloakUserId) {
        return readers.findByKeycloakUserId(keycloakUserId)
                .orElseThrow(() -> new NotFoundException("Tài khoản này không có hồ sơ độc giả"));
    }

    @Transactional(readOnly = true)
    public ReaderResponse toResponse(Reader reader) {
        long activeLoans = loanItems.countActiveByReaderId(reader.getId());
        long unpaidFines = fines.countByReaderIdAndStatus(reader.getId(), FineStatus.UNPAID);
        return ReaderResponse.from(reader, activeLoans, unpaidFines);
    }

    @Audited(action = "UPDATE", entityType = "READER")
    @Transactional
    public ReaderResponse updateProfile(Long readerId, String fullName, String phone) {
        Reader reader = readers.findById(readerId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ độc giả"));
        reader.setFullName(fullName.trim());
        reader.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        return toResponse(readers.save(reader));
    }

    private static String resolveFullName(String fullName, String username) {
        if (fullName != null && !fullName.isBlank()) {
            return fullName.trim();
        }
        return username;
    }
}
