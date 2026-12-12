package vn.edu.hutech.thuvien.admin.permission;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.admin.role.RoleResponse;
import vn.edu.hutech.thuvien.admin.role.RoleService;
import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.security.PermissionService;

/** Ma trận quyền: vai trò (Keycloak) x quyền chi tiết (PostgreSQL). */
@Service
public class PermissionMatrixService {

    static final String ADMIN_ROLE = "ADMIN";
    static final String ROLE_MANAGE = "ROLE_MANAGE";

    private final PermissionRepository permissions;
    private final RolePermissionRepository rolePermissions;
    private final RoleService roleService;
    private final PermissionService permissionService;

    public PermissionMatrixService(PermissionRepository permissions, RolePermissionRepository rolePermissions,
                                   RoleService roleService, PermissionService permissionService) {
        this.permissions = permissions;
        this.rolePermissions = rolePermissions;
        this.roleService = roleService;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return permissions.findAllByOrderByModuleAscCodeAsc().stream().map(PermissionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RolePermissionsResponse matrix() {
        List<RoleResponse> roles = roleService.list();
        List<Permission> all = permissions.findAllByOrderByModuleAscCodeAsc();
        Map<Long, String> codeById = all.stream().collect(Collectors.toMap(Permission::getId, Permission::getCode));

        Map<String, Set<String>> byRole = new LinkedHashMap<>();
        roles.forEach(r -> byRole.put(r.name(), new TreeSet<>()));
        for (RolePermission rp : rolePermissions.findAll()) {
            Set<String> codes = byRole.get(rp.getRoleName());
            String code = codeById.get(rp.getPermissionId());
            if (codes != null && code != null) { // bỏ qua dòng của vai trò đã không còn trong Keycloak
                codes.add(code);
            }
        }
        Map<String, List<String>> matrix = new LinkedHashMap<>();
        byRole.forEach((role, codes) -> matrix.put(role, List.copyOf(codes)));
        return new RolePermissionsResponse(roles, all.stream().map(PermissionResponse::from).toList(), matrix);
    }

    /** Thay toàn bộ quyền của vai trò rồi xóa cache để có hiệu lực ở lần gọi API kế tiếp. */
    @Audited(action = "PERMISSION_CHANGE", entityType = "ROLE_PERMISSION")
    @Transactional
    public RolePermissionResult replace(String roleName, List<String> codes) {
        roleService.get(roleName); // 404 nếu vai trò không tồn tại
        Set<String> wanted = new TreeSet<>(codes);

        List<Permission> found = permissions.findByCodeIn(wanted);
        Map<String, Permission> byCode = found.stream().collect(Collectors.toMap(Permission::getCode, Function.identity()));
        List<String> unknown = wanted.stream().filter(c -> !byCode.containsKey(c)).toList();
        if (!unknown.isEmpty()) {
            throw new BusinessException("Mã quyền không tồn tại: " + String.join(", ", unknown));
        }
        if (ADMIN_ROLE.equals(roleName) && !wanted.contains(ROLE_MANAGE)) {
            throw new BusinessException("Không được bỏ quyền ROLE_MANAGE khỏi vai trò ADMIN");
        }

        rolePermissions.deleteByRoleName(roleName);
        rolePermissions.saveAll(found.stream()
                .sorted(Comparator.comparing(Permission::getCode))
                .map(p -> new RolePermission(roleName, p.getId()))
                .toList());
        permissionService.evictCache();
        return new RolePermissionResult(roleName, List.copyOf(wanted));
    }
}
