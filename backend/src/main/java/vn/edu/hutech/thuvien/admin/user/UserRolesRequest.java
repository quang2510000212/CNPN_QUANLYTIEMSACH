package vn.edu.hutech.thuvien.admin.user;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** PUT /api/admin/users/{id}/roles: thay toàn bộ vai trò nghiệp vụ của người dùng. */
public record UserRolesRequest(@NotNull(message = "Danh sách vai trò không được để trống") List<String> roles) {
}
