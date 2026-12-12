package vn.edu.hutech.thuvien.admin.role;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakRole;
import vn.edu.hutech.thuvien.admin.permission.RolePermissionRepository;
import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.security.PermissionService;

/** Quản lý vai trò nghiệp vụ = realm role của Keycloak (US-03.3). */
@Service
public class RoleService {

    public static final String NAME_REGEX = "^[A-Z][A-Z0-9_]{2,30}$";
    public static final Set<String> SYSTEM_ROLES = Set.of("ADMIN", "LIBRARIAN", "READER");

    private static final Pattern NAME_PATTERN = Pattern.compile(NAME_REGEX);

    private final KeycloakAdminClient keycloak;
    private final RolePermissionRepository rolePermissions;
    private final PermissionService permissionService;

    public RoleService(KeycloakAdminClient keycloak, RolePermissionRepository rolePermissions,
                       PermissionService permissionService) {
        this.keycloak = keycloak;
        this.rolePermissions = rolePermissions;
        this.permissionService = permissionService;
    }

    /** Vai trò nghiệp vụ: bỏ default-roles-*, offline_access, uma_authorization của Keycloak. */
    public static boolean isBusinessRole(String name) {
        return name != null && !name.startsWith("default-roles-")
                && !name.equals("offline_access") && !name.equals("uma_authorization");
    }

    public List<RoleResponse> list() {
        return keycloak.listRoles().stream()
                .filter(r -> isBusinessRole(r.name()))
                .map(RoleService::toResponse)
                .sorted(Comparator.comparing(RoleResponse::name))
                .toList();
    }

    /** Lấy một vai trò nghiệp vụ; 404 nếu không có (kể cả vai trò mặc định của Keycloak). */
    public RoleResponse get(String name) {
        return toResponse(requireRole(name));
    }

    /** Vai trò theo biểu diễn Keycloak (có id), dùng khi gán cho người dùng. */
    public KeycloakRole requireRole(String name) {
        if (!isBusinessRole(name)) {
            throw new NotFoundException("Không tìm thấy vai trò " + name);
        }
        return keycloak.getRole(name);
    }

    @Audited(action = "CREATE", entityType = "ROLE")
    public RoleResponse create(String name, String description) {
        if (name == null || !NAME_PATTERN.matcher(name).matches()) {
            throw new BusinessException("Tên vai trò chỉ gồm chữ in hoa, số, dấu gạch dưới; bắt đầu bằng chữ, dài 3-31 ký tự");
        }
        String desc = normalize(description);
        keycloak.createRole(name, desc);
        return new RoleResponse(name, desc, SYSTEM_ROLES.contains(name));
    }

    @Audited(action = "UPDATE", entityType = "ROLE")
    public RoleResponse update(String name, String description) {
        requireRole(name);
        String desc = normalize(description);
        keycloak.updateRole(name, desc);
        return new RoleResponse(name, desc, SYSTEM_ROLES.contains(name));
    }

    @Audited(action = "DELETE", entityType = "ROLE")
    @Transactional
    public void delete(String name) {
        if (SYSTEM_ROLES.contains(name)) {
            throw new BusinessException("Không thể xóa vai trò hệ thống " + name);
        }
        requireRole(name);
        keycloak.deleteRole(name);
        rolePermissions.deleteByRoleName(name);
        permissionService.evictCache();
    }

    private static RoleResponse toResponse(KeycloakRole role) {
        return new RoleResponse(role.name(), role.description() == null ? "" : role.description(),
                SYSTEM_ROLES.contains(role.name()));
    }

    private static String normalize(String description) {
        return description == null ? "" : description.trim();
    }
}
