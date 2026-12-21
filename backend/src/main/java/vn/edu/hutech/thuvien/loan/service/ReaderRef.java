package vn.edu.hutech.thuvien.loan.service;

import vn.edu.hutech.thuvien.reader.entity.Reader;

/** Tham chiếu gọn tới độc giả trong Fine/Loan: { id, fullName, cardNumber }. */
public record ReaderRef(Long id, String fullName, String cardNumber) {

    public static ReaderRef of(Reader reader) {
        return new ReaderRef(reader.getId(), reader.getFullName(), reader.getCardNumber());
    }
}
