package vn.edu.hutech.thuvien.admin.role;

import jakarta.validation.constraints.Size;

/** PUT /api/admin/roles/{name}. */
public record UpdateRoleRequest(
        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description) {
}
