package vn.edu.hutech.thuvien.web;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.security.KeycloakJwtConverter;

/** Thông tin người dùng hiện tại; frontend dùng /api/me/permissions để ẩn/hiện menu và nút. */
@RestController
@RequestMapping("/api/me")
public class MeController {

    @GetMapping
    public Map<String, Object> me(JwtAuthenticationToken auth) {
        return Map.of(
                "id", nullToEmpty(auth.getToken().getSubject()),
                "username", username(auth),
                "email", nullToEmpty(auth.getToken().getClaimAsString("email")),
                "fullName", nullToEmpty(auth.getToken().getClaimAsString("name")),
                "roles", roles(auth),
                "permissions", permissions(auth));
    }

    @GetMapping("/permissions")
    public List<String> myPermissions(JwtAuthenticationToken auth) {
        return permissions(auth);
    }

    private static List<String> roles(JwtAuthenticationToken auth) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith(KeycloakJwtConverter.ROLE_PREFIX))
                .map(a -> a.substring(KeycloakJwtConverter.ROLE_PREFIX.length()))
                .sorted()
                .toList();
    }

    private static List<String> permissions(JwtAuthenticationToken auth) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> !a.startsWith(KeycloakJwtConverter.ROLE_PREFIX))
                .sorted()
                .toList();
    }

    private static String username(JwtAuthenticationToken auth) {
        String preferred = auth.getToken().getClaimAsString("preferred_username");
        return preferred != null ? preferred : auth.getName();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
