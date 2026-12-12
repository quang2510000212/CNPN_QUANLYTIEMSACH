package vn.edu.hutech.thuvien.admin.user;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** POST /api/admin/users; mật khẩu là mật khẩu tạm, người dùng bị bắt đổi khi đăng nhập. */
public record CreateUserRequest(
        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,50}$", message = "Tên đăng nhập 3-50 ký tự: chữ, số, . _ -")
        String username,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không hợp lệ")
        String email,

        @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String firstName,

        @Size(max = 100, message = "Họ tối đa 100 ký tự")
        String lastName,

        @NotBlank(message = "Mật khẩu không được để trống")
        @Size(min = 8, max = 100, message = "Mật khẩu tối thiểu 8 ký tự")
        String password,

        List<String> roles) {
}
