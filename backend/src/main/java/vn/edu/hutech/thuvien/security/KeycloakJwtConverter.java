package vn.edu.hutech.thuvien.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Chuyển JWT do Keycloak cấp thành Authentication của Spring Security:
 * <ul>
 *   <li>realm_access.roles (ADMIN, LIBRARIAN, READER) -> ROLE_ADMIN, ROLE_LIBRARIAN, ROLE_READER</li>
 *   <li>vai trò -> quyền chi tiết trong PostgreSQL (BOOK_VIEW, LOAN_CREATE...) dùng với @PreAuthorize("hasAuthority('...')")</li>
 * </ul>
 */
@Component
public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String ROLE_PREFIX = "ROLE_";

    private final PermissionService permissionService;

    public KeycloakJwtConverter(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<String> roles = extractRealmRoles(jwt);
        List<GrantedAuthority> authorities = new ArrayList<>();
        roles.forEach(role -> authorities.add(new SimpleGrantedAuthority(ROLE_PREFIX + role)));
        permissionService.permissionsForRoles(roles)
                .forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));

        String username = jwt.getClaimAsString("preferred_username");
        return new JwtAuthenticationToken(jwt, authorities, username != null ? username : jwt.getSubject());
    }

    public static Set<String> extractRealmRoles(Jwt jwt) {
        Set<String> roles = new TreeSet<>();
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> list) {
            for (Object role : list) {
                String name = String.valueOf(role);
                // bỏ các vai trò mặc định của Keycloak, chỉ giữ vai trò nghiệp vụ
                if (!name.startsWith("default-roles-") && !name.equals("offline_access")
                        && !name.equals("uma_authorization")) {
                    roles.add(name);
                }
            }
        }
        return roles;
    }
}
