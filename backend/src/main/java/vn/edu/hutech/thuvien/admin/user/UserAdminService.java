package vn.edu.hutech.thuvien.admin.user;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakRole;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakUser;
import vn.edu.hutech.thuvien.admin.role.RoleService;
import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.web.PageResponse;

/** Quản lý tài khoản người dùng thông qua Keycloak Admin REST API (US-03.4). */
@Service
public class UserAdminService {

    /** Lọc theo vai trò: lấy tối đa chừng này người dùng của vai trò rồi lọc/phân trang trong bộ nhớ. */
    private static final int ROLE_FILTER_LIMIT = 1000;

    private final KeycloakAdminClient keycloak;
    private final RoleService roleService;

    public UserAdminService(KeycloakAdminClient keycloak, RoleService roleService) {
        this.keycloak = keycloak;
        this.roleService = roleService;
    }

    public PageResponse<UserResponse> search(String search, String role, Boolean enabled, int page, int size) {
        String keyword = search == null || search.isBlank() ? null : search.trim();
        PageRequest pageable = PageRequest.of(page, size);
        List<KeycloakUser> users;
        long total;
        if (role != null && !role.isBlank()) {
            List<KeycloakUser> filtered = keycloak.listUsersByRole(role, 0, ROLE_FILTER_LIMIT).stream()
                    .filter(u -> enabled == null || enabled.equals(u.enabled()))
                    .filter(u -> keyword == null || matches(u, keyword))
                    .sorted(Comparator.comparing(u -> u.username() == null ? "" : u.username()))
                    .toList();
            total = filtered.size();
            int from = (int) Math.min((long) page * size, total);
            users = filtered.subList(from, (int) Math.min(from + (long) size, total));
        } else {
            total = keycloak.countUsers(keyword, enabled);
            users = keycloak.searchUsers(keyword, page * size, size, enabled);
        }
        List<UserResponse> content = users.stream().map(u -> toResponse(u, businessRoles(u.id()))).toList();
        return PageResponse.of(new PageImpl<>(content, pageable, total));
    }

    public UserResponse get(String id) {
        return toResponse(keycloak.getUser(id), businessRoles(id));
    }

    @Audited(action = "CREATE", entityType = "USER")
    public UserResponse create(String username, String email, String firstName, String lastName,
                               String password, List<String> roles) {
        List<KeycloakRole> toAssign = resolveRoles(roles);
        String id = keycloak.createUser(username.trim(), email.trim(), firstName, lastName, password);
        if (!toAssign.isEmpty()) {
            keycloak.addUserRealmRoles(id, toAssign);
        }
        return get(id);
    }

    @Audited(action = "UPDATE", entityType = "USER")
    public UserResponse update(String id, String email, String firstName, String lastName) {
        keycloak.updateUser(id, email.trim(), firstName, lastName);
        return get(id);
    }

    /** Khóa/mở khóa tài khoản; không cho người dùng tự khóa chính mình (currentUserId = sub của JWT). */
    @Audited(action = "UPDATE", entityType = "USER")
    public UserResponse setEnabled(String id, boolean enabled, String currentUserId) {
        if (!enabled && id.equals(currentUserId)) {
            throw new BusinessException("Không thể tự khóa tài khoản của chính mình");
        }
        keycloak.setUserEnabled(id, enabled);
        return get(id);
    }

    /** Thay toàn bộ vai trò nghiệp vụ; các vai trò mặc định của Keycloak được giữ nguyên. */
    @Audited(action = "UPDATE", entityType = "USER")
    public UserResponse setRoles(String id, List<String> roles) {
        List<KeycloakRole> wanted = resolveRoles(roles);
        List<KeycloakRole> current = keycloak.getUserRealmRoles(id).stream()
                .filter(r -> RoleService.isBusinessRole(r.name())).toList();
        Set<String> wantedNames = names(wanted);
        Set<String> currentNames = names(current);

        List<KeycloakRole> toAdd = wanted.stream().filter(r -> !currentNames.contains(r.name())).toList();
        List<KeycloakRole> toRemove = current.stream().filter(r -> !wantedNames.contains(r.name())).toList();
        if (!toAdd.isEmpty()) {
            keycloak.addUserRealmRoles(id, toAdd);
        }
        if (!toRemove.isEmpty()) {
            keycloak.removeUserRealmRoles(id, toRemove);
        }
        return get(id);
    }

    /** Gửi email yêu cầu đặt lại mật khẩu. */
    @Audited(action = "RESET_PASSWORD", entityType = "USER")
    public void resetPassword(String id) {
        keycloak.executeActionsEmail(id, List.of("UPDATE_PASSWORD"));
    }

    // ------------------------------------------------------------------ nội bộ

    /** Đổi tên vai trò sang đại diện Keycloak, 404 nếu có vai trò không tồn tại. */
    private List<KeycloakRole> resolveRoles(List<String> roles) {
        List<KeycloakRole> result = new ArrayList<>();
        if (roles != null) {
            new TreeSet<>(roles).forEach(name -> result.add(roleService.requireRole(name)));
        }
        return result;
    }

    private List<String> businessRoles(String userId) {
        return keycloak.getUserRealmRoles(userId).stream()
                .map(KeycloakRole::name)
                .filter(RoleService::isBusinessRole)
                .sorted()
                .toList();
    }

    private static Set<String> names(List<KeycloakRole> roles) {
        Set<String> names = new TreeSet<>();
        roles.forEach(r -> names.add(r.name()));
        return names;
    }

    private static boolean matches(KeycloakUser u, String keyword) {
        String k = keyword.toLowerCase();
        return contains(u.username(), k) || contains(u.email(), k)
                || contains(u.firstName(), k) || contains(u.lastName(), k);
    }

    private static boolean contains(String value, String lowerKeyword) {
        return value != null && value.toLowerCase().contains(lowerKeyword);
    }

    private static UserResponse toResponse(KeycloakUser u, List<String> roles) {
        Instant createdAt = u.createdTimestamp() == null ? null : Instant.ofEpochMilli(u.createdTimestamp());
        return new UserResponse(u.id(), u.username(), u.email(), u.firstName(), u.lastName(),
                Boolean.TRUE.equals(u.enabled()), roles, createdAt);
    }
}
