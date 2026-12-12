package vn.edu.hutech.thuvien.loan.service;

import java.util.List;

import vn.edu.hutech.thuvien.reader.web.ReaderResponse;

/** Kết quả GET /api/loans/check. unpaidFines là số khoản phạt chưa đóng. */
public record LoanCheckResponse(
        ReaderResponse reader,
        boolean eligible,
        List<String> reasons,
        long activeLoans,
        int maxBooks,
        long unpaidFines) {
}
