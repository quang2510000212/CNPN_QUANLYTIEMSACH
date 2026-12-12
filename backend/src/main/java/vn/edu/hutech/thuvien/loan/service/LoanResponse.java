package vn.edu.hutech.thuvien.loan.service;

import java.time.Instant;
import java.util.List;

import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;

/** Loan theo docs/api-contract.md mục 7. */
public record LoanResponse(
        Long id,
        ReaderRef reader,
        List<LoanItemResponse> items,
        Instant createdAt,
        String createdBy) {

    public static LoanResponse of(Loan loan, List<LoanItem> items) {
        return new LoanResponse(loan.getId(), ReaderRef.of(loan.getReader()),
                items.stream().map(LoanItemResponse::from).toList(), loan.getCreatedAt(), loan.getCreatedBy());
    }
}
