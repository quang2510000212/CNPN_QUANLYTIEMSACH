package vn.edu.hutech.thuvien.loan.repository;

/** Kết quả query native đếm lượt mượn theo tháng: month = "YYYY-MM", cnt = số lượt. */
public interface MonthlyCount {

    String getMonth();

    Long getCnt();
}
