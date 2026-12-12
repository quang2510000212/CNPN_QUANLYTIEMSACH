package vn.edu.hutech.thuvien.admin.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PUT /api/admin/users/{id}. */
public record UpdateUserRequest(
        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        String email,

        @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String firstName,

        @Size(max = 100, message = "Họ tối đa 100 ký tự")
        String lastName) {
}
