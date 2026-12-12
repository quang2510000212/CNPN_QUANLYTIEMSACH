package vn.edu.hutech.thuvien.admin.keycloak;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Người dùng theo biểu diễn của Keycloak Admin API (createdTimestamp: epoch mili giây). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakUser(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        Boolean enabled,
        Long createdTimestamp) {
}
