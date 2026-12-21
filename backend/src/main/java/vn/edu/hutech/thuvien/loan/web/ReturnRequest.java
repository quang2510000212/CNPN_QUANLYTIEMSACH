package vn.edu.hutech.thuvien.loan.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

/** Body của POST /api/loans/return. */
public record ReturnRequest(@NotEmpty(message = "Cần ít nhất một cuốn sách để trả") List<@Valid ReturnItemRequest> items) {
}
