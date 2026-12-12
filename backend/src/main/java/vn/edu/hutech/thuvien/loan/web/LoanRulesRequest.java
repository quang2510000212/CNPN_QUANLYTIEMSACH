package vn.edu.hutech.thuvien.loan.web;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body của PUT /api/loan-rules: các số nguyên > 0 (phạt/ngày và số lần gia hạn cho phép bằng 0), tỷ lệ phạt 0..5. */
public record LoanRulesRequest(
        @NotNull(message = "Số ngày mượn là bắt buộc") @Min(value = 1, message = "Số ngày mượn phải lớn hơn 0")
        Integer loanDays,
        @NotNull(message = "Số sách tối đa của sinh viên là bắt buộc")
        @Min(value = 1, message = "Số sách tối đa của sinh viên phải lớn hơn 0")
        Integer maxBooksStudent,
        @NotNull(message = "Số sách tối đa của giảng viên là bắt buộc")
        @Min(value = 1, message = "Số sách tối đa của giảng viên phải lớn hơn 0")
        Integer maxBooksLecturer,
        @NotNull(message = "Tiền phạt mỗi ngày là bắt buộc") @Min(value = 0, message = "Tiền phạt mỗi ngày không được âm")
        Long finePerDay,
        @NotNull(message = "Tỷ lệ phạt hư hỏng là bắt buộc")
        @DecimalMin(value = "0", message = "Tỷ lệ phạt hư hỏng phải từ 0 đến 5")
        @DecimalMax(value = "5", message = "Tỷ lệ phạt hư hỏng phải từ 0 đến 5")
        BigDecimal damageFineRate,
        @NotNull(message = "Tỷ lệ phạt mất sách là bắt buộc")
        @DecimalMin(value = "0", message = "Tỷ lệ phạt mất sách phải từ 0 đến 5")
        @DecimalMax(value = "5", message = "Tỷ lệ phạt mất sách phải từ 0 đến 5")
        BigDecimal lostFineRate,
        @NotNull(message = "Số ngày giữ sách đặt trước là bắt buộc")
        @Min(value = 1, message = "Số ngày giữ sách phải lớn hơn 0")
        Integer holdDays,
        @NotNull(message = "Số lần gia hạn tối đa là bắt buộc") @Min(value = 0, message = "Số lần gia hạn không được âm")
        Integer maxRenewals) {
}
