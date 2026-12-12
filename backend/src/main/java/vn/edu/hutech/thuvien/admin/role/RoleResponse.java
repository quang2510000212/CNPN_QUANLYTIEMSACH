package vn.edu.hutech.thuvien.admin.role;

/** Vai trò trả về cho frontend; system = vai trò hệ thống (ADMIN, LIBRARIAN, READER), không xóa được. */
public record RoleResponse(String name, String description, boolean system) {
}
