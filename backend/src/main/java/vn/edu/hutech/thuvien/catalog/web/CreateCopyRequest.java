package vn.edu.hutech.thuvien.catalog.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body POST /api/books/{id}/copies. */
public record CreateCopyRequest(
        @NotBlank(message = "Mã vạch không được để trống")
        @Size(max = 30, message = "Mã vạch tối đa 30 ký tự")
        String barcode,

        @Size(max = 100, message = "Vị trí kệ tối đa 100 ký tự")
        String shelfLocation) {
}
