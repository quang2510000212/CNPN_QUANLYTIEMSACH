package vn.edu.hutech.thuvien.loan.web;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Body của POST /api/loans. */
public record CreateLoanRequest(
        @NotNull(message = "Độc giả là bắt buộc") Long readerId,
        @NotEmpty(message = "Cần ít nhất một mã vạch") List<@NotBlank(message = "Mã vạch không được để trống") String> barcodes) {
}
