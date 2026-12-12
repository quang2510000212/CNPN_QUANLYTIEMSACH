package vn.edu.hutech.thuvien.catalog.web;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Body POST/PUT /api/books. */
public record BookRequest(
        @NotBlank(message = "ISBN không được để trống")
        @Pattern(regexp = "^(?=(?:[^0-9]*[0-9]){10,13}[^0-9]*$)[0-9-]+$",
                message = "ISBN gồm 10 đến 13 chữ số, có thể có dấu gạch ngang")
        String isbn,

        @NotBlank(message = "Tên sách không được để trống")
        @Size(max = 255, message = "Tên sách tối đa 255 ký tự")
        String title,

        @NotEmpty(message = "Phải chọn ít nhất một tác giả")
        List<@NotNull(message = "Mã tác giả không hợp lệ") Long> authorIds,

        @NotNull(message = "Phải chọn thể loại")
        Long categoryId,

        @NotNull(message = "Phải chọn nhà xuất bản")
        Long publisherId,

        @Min(value = 1000, message = "Năm xuất bản không hợp lệ")
        @Max(value = 2100, message = "Năm xuất bản không hợp lệ")
        Integer publishYear,

        String description,

        @PositiveOrZero(message = "Giá không được âm")
        Long price) {
}
