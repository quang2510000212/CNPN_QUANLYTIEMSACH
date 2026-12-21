package vn.edu.hutech.thuvien.admin.permission;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** PUT /api/admin/role-permissions/{roleName}: thay toàn bộ danh sách quyền của vai trò. */
public record UpdateRolePermissionsRequest(
        @NotNull(message = "Danh sách quyền không được để trống")
        List<String> permissions) {
}
