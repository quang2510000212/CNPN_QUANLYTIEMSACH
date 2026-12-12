package vn.edu.hutech.thuvien.loan.web;

import jakarta.validation.constraints.NotNull;

import vn.edu.hutech.thuvien.loan.entity.ItemCondition;

/** Một cuốn được trả: lượt mượn và tình trạng GOOD | DAMAGED | LOST. */
public record ReturnItemRequest(
        @NotNull(message = "Lượt mượn là bắt buộc") Long loanItemId,
        @NotNull(message = "Tình trạng sách là bắt buộc") ItemCondition condition) {
}
