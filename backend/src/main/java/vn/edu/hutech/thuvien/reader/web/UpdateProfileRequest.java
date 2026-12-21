package vn.edu.hutech.thuvien.reader.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PUT /api/me/profile: độc giả tự sửa họ tên và số điện thoại. */
public record UpdateProfileRequest(
        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 150, message = "Họ tên tối đa 150 ký tự")
        String fullName,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        @Pattern(regexp = "^[0-9+()\\-\\s]*$", message = "Số điện thoại chỉ gồm chữ số và các ký tự + ( ) -")
        String phone) {
}
