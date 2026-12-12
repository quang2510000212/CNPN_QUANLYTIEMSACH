package vn.edu.hutech.thuvien.dashboard.service;

/** GET /api/dashboard/summary. unpaidFinesTotal là tổng tiền (VND) các khoản phạt chưa đóng. */
public record DashboardSummary(
        long totalTitles,
        long totalCopies,
        long activeLoans,
        long overdueLoans,
        long activeReaders,
        long unpaidFinesTotal) {
}
