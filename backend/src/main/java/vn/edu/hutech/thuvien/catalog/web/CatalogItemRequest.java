package vn.edu.hutech.thuvien.catalog.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body POST/PUT của thể loại, tác giả, nhà xuất bản. */
public record CatalogItemRequest(
        @NotBlank(message = "Tên không được để trống")
        @Size(max = 150, message = "Tên tối đa 150 ký tự")
        String name,

        @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
        String description) {
}
