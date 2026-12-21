package vn.edu.hutech.thuvien.web;

import java.util.List;

/** GET /api/me. readerId là null nếu người dùng không phải độc giả. */
public record MeResponse(
        String id,
        String username,
        String email,
        String fullName,
        List<String> roles,
        List<String> permissions,
        Long readerId) {
}
