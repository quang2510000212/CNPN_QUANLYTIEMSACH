package vn.edu.hutech.thuvien.loan.service;

import java.time.Instant;
import java.time.LocalDate;

/**
 * MyLoan theo docs/api-contract.md mục 1. Với sách đã trả: returnedAt có giá trị, daysLeft = null,
 * overdue = false, canRenew = false.
 */
public record MyLoanResponse(
        Long loanItemId,
        Long loanId,
        BookInfo book,
        String copyBarcode,
        Instant borrowedAt,
        LocalDate dueDate,
        Instant returnedAt,
        Integer daysLeft,
        boolean overdue,
        int renewCount,
        boolean canRenew) {

    /** Sách trong lượt mượn: { id, title, coverUrl }. */
    public record BookInfo(Long id, String title, String coverUrl) {
    }
}
