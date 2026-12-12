package vn.edu.hutech.thuvien.admin.permission;

import java.io.Serializable;
import java.util.Objects;

/** Khóa chính kép (role_name, permission_id) của bảng role_permissions. */
public class RolePermissionId implements Serializable {

    private String roleName;
    private Long permissionId;

    public RolePermissionId() {
    }

    public RolePermissionId(String roleName, Long permissionId) {
        this.roleName = roleName;
        this.permissionId = permissionId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RolePermissionId other)) {
            return false;
        }
        return Objects.equals(roleName, other.roleName) && Objects.equals(permissionId, other.permissionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roleName, permissionId);
    }
}
