package vn.edu.hutech.thuvien.admin.keycloak;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Sự kiện đăng nhập của Keycloak (time: epoch mili giây). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakEvent(
        Long time,
        String type,
        String userId,
        String ipAddress,
        String error,
        Map<String, String> details) {
}
