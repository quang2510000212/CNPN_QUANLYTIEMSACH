package vn.edu.hutech.thuvien.admin.permission;

import java.util.List;

/** Kết quả PUT /api/admin/role-permissions/{roleName}. */
public record RolePermissionResult(String role, List<String> permissions) {
}
