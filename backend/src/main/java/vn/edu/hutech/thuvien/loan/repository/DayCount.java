package vn.edu.hutech.thuvien.loan.repository;

/** Kết quả query native đếm theo ngày: day = "YYYY-MM-DD", cnt = số lượng. */
public interface DayCount {

    String getDay();

    Long getCnt();
}
