package vn.edu.hutech.thuvien.admin.keycloak;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Realm role theo biểu diễn của Keycloak Admin API. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakRole(String id, String name, String description) {
}
