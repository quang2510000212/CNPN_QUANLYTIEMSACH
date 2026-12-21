package vn.edu.hutech.thuvien.admin.user;

import java.time.Instant;
import java.util.List;

/** Người dùng Keycloak; roles chỉ gồm vai trò nghiệp vụ. */
public record UserResponse(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        boolean enabled,
        List<String> roles,
        Instant createdAt) {
}
