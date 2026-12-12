package vn.edu.hutech.thuvien.loan.service;

/** Kết quả GET /api/loan-items/by-barcode/{barcode}: lượt mượn đang mở và số tiền phạt ước tính nếu trả hôm nay. */
public record ReturnLookupResponse(
        LoanItemResponse loanItem,
        LoanResponse loan,
        ReaderRef reader,
        long overdueDays,
        long estimatedFine) {
}
