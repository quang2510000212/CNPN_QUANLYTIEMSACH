package vn.edu.hutech.thuvien.admin.permission;

public record PermissionResponse(Long id, String code, String module, String description) {

    static PermissionResponse from(Permission p) {
        return new PermissionResponse(p.getId(), p.getCode(), p.getModule(), p.getDescription());
    }
}
