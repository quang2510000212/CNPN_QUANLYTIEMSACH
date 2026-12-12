package vn.edu.hutech.thuvien.admin.role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** POST /api/admin/roles. */
public record RoleRequest(
        @NotBlank(message = "Tên vai trò không được để trống")
        @Pattern(regexp = RoleService.NAME_REGEX,
                message = "Tên vai trò gồm chữ in hoa, số, dấu gạch dưới; bắt đầu bằng chữ, dài 3-31 ký tự")
        String name,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description) {
}
