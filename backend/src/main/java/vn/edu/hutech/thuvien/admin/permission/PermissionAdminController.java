package vn.edu.hutech.thuvien.admin.permission;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Danh sách quyền và ma trận vai trò - quyền, yêu cầu quyền ROLE_MANAGE. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('ROLE_MANAGE')")
public class PermissionAdminController {

    private final PermissionMatrixService service;

    public PermissionAdminController(PermissionMatrixService service) {
        this.service = service;
    }

    @GetMapping("/permissions")
    public List<PermissionResponse> permissions() {
        return service.listPermissions();
    }

    @GetMapping("/role-permissions")
    public RolePermissionsResponse matrix() {
        return service.matrix();
    }

    @PutMapping("/role-permissions/{roleName}")
    public RolePermissionResult replace(@PathVariable String roleName,
                                        @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return service.replace(roleName, request.permissions());
    }
}
