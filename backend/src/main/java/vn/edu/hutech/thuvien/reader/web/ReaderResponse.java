package vn.edu.hutech.thuvien.reader.web;

import java.time.Instant;
import java.time.LocalDate;

import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;

/** Reader theo docs/api-contract.md mục 6. unpaidFines là số khoản phạt chưa thu. */
public record ReaderResponse(
        Long id,
        String cardNumber,
        String fullName,
        String email,
        String phone,
        ReaderType type,
        LocalDate cardExpiry,
        ReaderStatus status,
        String keycloakUserId,
        long activeLoans,
        long unpaidFines,
        Instant createdAt) {

    public static ReaderResponse from(Reader r, long activeLoans, long unpaidFines) {
        return new ReaderResponse(r.getId(), r.getCardNumber(), r.getFullName(), r.getEmail(), r.getPhone(),
                r.getType(), r.getCardExpiry(), r.getStatus(), r.getKeycloakUserId(),
                activeLoans, unpaidFines, r.getCreatedAt());
    }
}
