package vn.edu.hutech.thuvien.loan.repository;

/** Số lượt mượn của một thể loại (kết quả query gom nhóm). */
public record CategoryLoanCount(String category, Long count) {
}
