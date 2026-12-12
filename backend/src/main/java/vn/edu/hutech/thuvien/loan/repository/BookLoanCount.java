package vn.edu.hutech.thuvien.loan.repository;

/** Số lượt mượn của một đầu sách (kết quả query gom nhóm). */
public record BookLoanCount(Long bookId, String title, Long count) {
}
