package vn.edu.hutech.thuvien.loan.repository;

/** Số lượt mượn của một đầu sách trong một khoảng thời gian (kết quả query gom nhóm). */
public record BookLoanTotal(Long bookId, Long count) {
}
