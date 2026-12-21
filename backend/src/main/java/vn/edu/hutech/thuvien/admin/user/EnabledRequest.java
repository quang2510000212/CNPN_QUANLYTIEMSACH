package vn.edu.hutech.thuvien.admin.user;

import jakarta.validation.constraints.NotNull;

/** PUT /api/admin/users/{id}/enabled. */
public record EnabledRequest(@NotNull(message = "Thiếu trường enabled") Boolean enabled) {
}
