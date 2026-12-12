package vn.edu.hutech.thuvien.admin.permission;

import java.util.List;
import java.util.Map;

import vn.edu.hutech.thuvien.admin.role.RoleResponse;

/** GET /api/admin/role-permissions: danh sách vai trò, quyền và ma trận vai trò -> mã quyền. */
public record RolePermissionsResponse(
        List<RoleResponse> roles,
        List<PermissionResponse> permissions,
        Map<String, List<String>> matrix) {
}
