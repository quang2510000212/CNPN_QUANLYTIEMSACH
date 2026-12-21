package vn.edu.hutech.thuvien.catalog.repository;

/** Số bản sao của một đầu sách: tổng và số bản đang AVAILABLE (kết quả query gom nhóm theo book_id). */
public record BookCopyCount(Long bookId, Long total, Long available) {
}
