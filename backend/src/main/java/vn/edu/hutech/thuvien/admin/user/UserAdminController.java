package vn.edu.hutech.thuvien.admin.user;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.common.web.PageResponse;

/** Quản trị người dùng qua Keycloak, yêu cầu quyền USER_MANAGE. */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class UserAdminController {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserAdminService service;

    public UserAdminController(UserAdminService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<UserResponse> search(@RequestParam(required = false) String search,
                                             @RequestParam(required = false) String role,
                                             @RequestParam(required = false) Boolean enabled,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return service.search(search, role, enabled, Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return service.create(request.username(), request.email(), request.firstName(), request.lastName(),
                request.password(), request.roles());
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable String id, @Valid @RequestBody UpdateUserRequest request) {
        return service.update(id, request.email(), request.firstName(), request.lastName());
    }

    @PutMapping("/{id}/enabled")
    public UserResponse setEnabled(@PathVariable String id, @Valid @RequestBody EnabledRequest request,
                                   JwtAuthenticationToken auth) {
        return service.setEnabled(id, request.enabled(), auth.getToken().getSubject());
    }

    @PutMapping("/{id}/roles")
    public UserResponse setRoles(@PathVariable String id, @Valid @RequestBody UserRolesRequest request) {
        return service.setRoles(id, request.roles());
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable String id) {
        service.resetPassword(id);
    }
}
