package vn.edu.hutech.thuvien.loan.repository;

/** Số lượng theo độc giả (kết quả query gom nhóm theo reader_id). */
public record ReaderCount(Long readerId, Long count) {
}
