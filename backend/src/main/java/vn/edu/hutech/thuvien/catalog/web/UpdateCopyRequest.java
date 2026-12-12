package vn.edu.hutech.thuvien.catalog.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;

/** Body PUT /api/copies/{id}. */
public record UpdateCopyRequest(
        @Size(max = 100, message = "Vị trí kệ tối đa 100 ký tự")
        String shelfLocation,

        @NotNull(message = "Trạng thái không được để trống")
        CopyStatus status) {
}
