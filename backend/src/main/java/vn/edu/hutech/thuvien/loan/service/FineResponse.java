package vn.edu.hutech.thuvien.loan.service;

import java.time.Instant;

import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;

/** Fine theo docs/api-contract.md mục 7. bookTitle/loanItemId null nếu khoản phạt không gắn lượt mượn. */
public record FineResponse(
        Long id,
        ReaderRef reader,
        Long loanItemId,
        String bookTitle,
        long amount,
        FineReason reason,
        FineStatus status,
        Instant createdAt,
        Instant paidAt,
        String collectedBy) {

    public static FineResponse from(Fine fine) {
        LoanItem item = fine.getLoanItem();
        return new FineResponse(fine.getId(), ReaderRef.of(fine.getReader()),
                item == null ? null : item.getId(),
                item == null ? null : item.getCopy().getBook().getTitle(),
                fine.getAmount(), fine.getReason(), fine.getStatus(),
                fine.getCreatedAt(), fine.getPaidAt(), fine.getCollectedBy());
    }
}
