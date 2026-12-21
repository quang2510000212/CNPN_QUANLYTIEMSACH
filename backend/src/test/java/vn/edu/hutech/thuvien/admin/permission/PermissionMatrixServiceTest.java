package vn.edu.hutech.thuvien.admin.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.admin.role.RoleResponse;
import vn.edu.hutech.thuvien.admin.role.RoleService;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.security.PermissionService;

@ExtendWith(MockitoExtension.class)
class PermissionMatrixServiceTest {

    @Mock
    PermissionRepository permissions;

    @Mock
    RolePermissionRepository rolePermissions;

    @Mock
    RoleService roleService;

    @Mock
    PermissionService permissionService;

    @InjectMocks
    PermissionMatrixService service;

    private static Permission permission(long id, String code) {
        Permission p = new Permission();
        ReflectionTestUtils.setField(p, "id", id);
        ReflectionTestUtils.setField(p, "code", code);
        ReflectionTestUtils.setField(p, "module", "Hệ thống");
        ReflectionTestUtils.setField(p, "description", code);
        return p;
    }

    @Test
    void matrixGroupsCodesByRoleAndIgnoresUnknownRoles() {
        when(roleService.list()).thenReturn(List.of(
                new RoleResponse("ADMIN", "", true), new RoleResponse("THU_KHO", "", false)));
        when(permissions.findAllByOrderByModuleAscCodeAsc())
                .thenReturn(List.of(permission(1, "BOOK_VIEW"), permission(2, "ROLE_MANAGE")));
        when(rolePermissions.findAll()).thenReturn(List.of(
                new RolePermission("ADMIN", 2L), new RolePermission("ADMIN", 1L),
                new RolePermission("DA_XOA", 1L)));

        RolePermissionsResponse result = service.matrix();

        assertThat(result.matrix()).containsOnlyKeys("ADMIN", "THU_KHO");
        assertThat(result.matrix().get("ADMIN")).containsExactly("BOOK_VIEW", "ROLE_MANAGE");
        assertThat(result.matrix().get("THU_KHO")).isEmpty();
        assertThat(result.permissions()).hasSize(2);
    }

    @Test
    void replaceUnknownRoleIsNotFound() {
        when(roleService.get("XYZ")).thenThrow(new NotFoundException("Không tìm thấy vai trò XYZ"));

        assertThatThrownBy(() -> service.replace("XYZ", List.of("BOOK_VIEW"))).isInstanceOf(NotFoundException.class);
        verify(rolePermissions, never()).deleteByRoleName(any());
    }

    @Test
    void replaceUnknownPermissionCodeIsRejected() {
        when(permissions.findByCodeIn(any())).thenReturn(List.of(permission(1, "BOOK_VIEW")));

        assertThatThrownBy(() -> service.replace("LIBRARIAN", List.of("BOOK_VIEW", "KHONG_CO")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("KHONG_CO");
        verify(rolePermissions, never()).deleteByRoleName(any());
        verify(permissionService, never()).evictCache();
    }

    @Test
    void replaceCannotRemoveRoleManageFromAdmin() {
        when(permissions.findByCodeIn(any())).thenReturn(List.of(permission(1, "BOOK_VIEW")));

        assertThatThrownBy(() -> service.replace("ADMIN", List.of("BOOK_VIEW")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ROLE_MANAGE");
        verify(rolePermissions, never()).deleteByRoleName(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void replaceSavesNewRowsAndEvictsCache() {
        when(permissions.findByCodeIn(any()))
                .thenReturn(List.of(permission(1, "BOOK_VIEW"), permission(3, "BOOK_MANAGE")));

        RolePermissionResult result = service.replace("LIBRARIAN", List.of("BOOK_VIEW", "BOOK_MANAGE", "BOOK_VIEW"));

        verify(rolePermissions).deleteByRoleName("LIBRARIAN");
        ArgumentCaptor<List<RolePermission>> saved = ArgumentCaptor.forClass(List.class);
        verify(rolePermissions).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(RolePermission::getPermissionId).containsExactly(3L, 1L);
        verify(permissionService).evictCache();
        assertThat(result.permissions()).containsExactly("BOOK_MANAGE", "BOOK_VIEW");
        assertThat(result.role()).isEqualTo("LIBRARIAN");
    }

    @Test
    void replaceAdminKeepingRoleManageSucceeds() {
        when(permissions.findByCodeIn(any()))
                .thenReturn(List.of(permission(1, "BOOK_VIEW"), permission(2, "ROLE_MANAGE")));

        RolePermissionResult result = service.replace("ADMIN", List.of("BOOK_VIEW", "ROLE_MANAGE"));

        verify(rolePermissions).deleteByRoleName("ADMIN");
        verify(permissionService).evictCache();
        assertThat(result.permissions()).containsExactly("BOOK_VIEW", "ROLE_MANAGE");
    }

    @Test
    void replaceNonAdminRoleMayOmitRoleManage() {
        when(permissions.findByCodeIn(any())).thenReturn(List.of(permission(1, "BOOK_VIEW")));

        RolePermissionResult result = service.replace("READER", List.of("BOOK_VIEW"));

        assertThat(result.permissions()).containsExactly("BOOK_VIEW");
        verify(permissionService).evictCache();
    }
}
