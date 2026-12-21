package vn.edu.hutech.thuvien.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.Authentication;

class KeycloakJwtConverterTest {

    private final PermissionService permissionService = mock(PermissionService.class);
    private final KeycloakJwtConverter converter = new KeycloakJwtConverter(permissionService);

    private static Jwt jwt(Map<String, Object> claims) {
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "none"), claims);
    }

    @Test
    void mapsRealmRolesAndPermissionsAndSkipsDefaultRoles() {
        when(permissionService.permissionsForRoles(anyCollection())).thenReturn(Set.of("BOOK_VIEW", "LOAN_CREATE"));
        Jwt jwt = jwt(Map.of(
                "sub", "u-1",
                "preferred_username", "thuthu",
                "realm_access", Map.of("roles",
                        List.of("LIBRARIAN", "default-roles-thu-vien", "offline_access", "uma_authorization"))));

        Authentication auth = converter.convert(jwt);

        assertThat(auth.getName()).isEqualTo("thuthu");
        assertThat(auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList())
                .containsExactlyInAnyOrder("ROLE_LIBRARIAN", "BOOK_VIEW", "LOAN_CREATE")
                .doesNotContain("ROLE_offline_access", "ROLE_uma_authorization");
    }

    @Test
    void fallsBackToSubjectWhenNoRealmAccess() {
        when(permissionService.permissionsForRoles(anyCollection())).thenReturn(Set.of());
        Authentication auth = converter.convert(jwt(Map.of("sub", "u-2")));

        assertThat(auth.getName()).isEqualTo("u-2");
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    void passesOnlyBusinessRolesToPermissionLookup() {
        when(permissionService.permissionsForRoles(anyCollection())).thenReturn(Set.of());
        Jwt jwt = jwt(Map.of("sub", "u-3", "realm_access", Map.of("roles",
                List.of("default-roles-thu-vien", "offline_access", "uma_authorization"))));

        Authentication auth = converter.convert(jwt);

        assertThat(KeycloakJwtConverter.extractRealmRoles(jwt)).isEmpty();
        assertThat(auth.getAuthorities()).isEmpty();
    }

    @Test
    void multipleBusinessRolesAreAllMapped() {
        assertThat(KeycloakJwtConverter.extractRealmRoles(jwt(Map.of("sub", "u-4", "realm_access",
                Map.of("roles", List.of("READER", "LIBRARIAN", "default-roles-thu-vien"))))))
                .containsExactly("LIBRARIAN", "READER");
    }
}
