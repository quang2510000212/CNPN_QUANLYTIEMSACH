package vn.edu.hutech.thuvien.admin.permission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/** Một dòng của ma trận quyền: vai trò (realm role Keycloak) được cấp một quyền. */
@Entity
@Table(name = "role_permissions")
@IdClass(RolePermissionId.class)
public class RolePermission {

    @Id
    @Column(name = "role_name")
    private String roleName;

    @Id
    @Column(name = "permission_id")
    private Long permissionId;

    protected RolePermission() {
    }

    public RolePermission(String roleName, Long permissionId) {
        this.roleName = roleName;
        this.permissionId = permissionId;
    }

    public String getRoleName() {
        return roleName;
    }

    public Long getPermissionId() {
        return permissionId;
    }
}
