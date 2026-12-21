package vn.edu.hutech.thuvien.reader.web;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import vn.edu.hutech.thuvien.reader.entity.ReaderType;

/** Body POST/PUT /api/readers. */
public record ReaderRequest(
        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 150, message = "Họ tên tối đa 150 ký tự")
        String fullName,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        @Size(max = 150, message = "Email tối đa 150 ký tự")
        String email,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        @Pattern(regexp = "^[0-9+()\\-\\s]*$", message = "Số điện thoại chỉ gồm chữ số và các ký tự + ( ) -")
        String phone,

        @NotNull(message = "Phải chọn loại độc giả")
        ReaderType type,

        @NotNull(message = "Hạn thẻ không được để trống")
        LocalDate cardExpiry) {
}
