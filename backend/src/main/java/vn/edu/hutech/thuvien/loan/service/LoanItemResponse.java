package vn.edu.hutech.thuvien.loan.service;

import java.time.Instant;
import java.time.LocalDate;

import vn.edu.hutech.thuvien.loan.entity.ItemCondition;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;

/** LoanItem theo docs/api-contract.md mục 7 (cần nạp sẵn copy và book). */
public record LoanItemResponse(
        Long id,
        Long copyId,
        String copyBarcode,
        BookRef book,
        LocalDate dueDate,
        Instant returnedAt,
        ItemCondition condition,
        int renewCount) {

    public static LoanItemResponse from(LoanItem item) {
        return new LoanItemResponse(item.getId(), item.getCopy().getId(), item.getCopy().getBarcode(),
                BookRef.of(item.getCopy().getBook()), item.getDueDate(), item.getReturnedAt(),
                item.getCondition(), item.getRenewCount());
    }
}
