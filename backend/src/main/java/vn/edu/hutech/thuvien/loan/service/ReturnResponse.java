package vn.edu.hutech.thuvien.loan.service;

import java.util.List;

/** Kết quả POST /api/loans/return: các dòng đã trả và khoản phạt phát sinh. */
public record ReturnResponse(List<LoanItemResponse> returned, List<FineResponse> fines) {
}
