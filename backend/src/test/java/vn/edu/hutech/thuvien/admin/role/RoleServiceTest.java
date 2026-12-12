package vn.edu.hutech.thuvien.admin.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakRole;
import vn.edu.hutech.thuvien.admin.permission.RolePermissionRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.security.PermissionService;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    KeycloakAdminClient keycloak;

    @Mock
    RolePermissionRepository rolePermissions;

    @Mock
    PermissionService permissionService;

    @InjectMocks
    RoleService service;

    private static KeycloakRole role(String name, String description) {
        return new KeycloakRole("id-" + name, name, description);
    }

    @Test
    void listHidesKeycloakDefaultRolesAndMarksSystemRoles() {
        when(keycloak.listRoles()).thenReturn(List.of(
                role("default-roles-thu-vien", null),
                role("offline_access", null),
                role("uma_authorization", null),
                role("READER", "Độc giả"),
                role("ADMIN", "Quản trị"),
                role("THU_KHO", null)));

        List<RoleResponse> roles = service.list();

        assertThat(roles).extracting(RoleResponse::name).containsExactly("ADMIN", "READER", "THU_KHO");
        assertThat(roles).extracting(RoleResponse::system).containsExactly(true, true, false);
        assertThat(roles.get(2).description()).isEmpty();
    }

    @Test
    void createRejectsInvalidName() {
        assertThatThrownBy(() -> service.create("thu kho", "x")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.create("AB", "x")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.create("1ABC", "x")).isInstanceOf(BusinessException.class);
        verify(keycloak, never()).createRole(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void createCallsKeycloakAndReturnsRole() {
        RoleResponse created = service.create("THU_KHO", " Thủ kho ");

        verify(keycloak).createRole("THU_KHO", "Thủ kho");
        assertThat(created).isEqualTo(new RoleResponse("THU_KHO", "Thủ kho", false));
    }

    @Test
    void createPropagatesConflictFromKeycloak() {
        org.mockito.Mockito.doThrow(new ConflictException("Vai trò THU_KHO đã tồn tại"))
                .when(keycloak).createRole("THU_KHO", "");

        assertThatThrownBy(() -> service.create("THU_KHO", null)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateUnknownRoleIsNotFound() {
        when(keycloak.getRole("THU_KHO")).thenThrow(new NotFoundException("Không tìm thấy vai trò THU_KHO"));

        assertThatThrownBy(() -> service.update("THU_KHO", "mô tả")).isInstanceOf(NotFoundException.class);
        verify(keycloak, never()).updateRole(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updateChangesDescription() {
        when(keycloak.getRole("THU_KHO")).thenReturn(role("THU_KHO", "cũ"));

        RoleResponse updated = service.update("THU_KHO", "mới");

        verify(keycloak).updateRole("THU_KHO", "mới");
        assertThat(updated.description()).isEqualTo("mới");
    }

    @Test
    void deleteSystemRoleIsRejected() {
        assertThatThrownBy(() -> service.delete("ADMIN")).isInstanceOf(BusinessException.class);
        verify(keycloak, never()).deleteRole(org.mockito.ArgumentMatchers.any());
        verify(permissionService, never()).evictCache();
    }

    @Test
    void deleteRemovesRoleRowsAndEvictsCache() {
        when(keycloak.getRole("THU_KHO")).thenReturn(role("THU_KHO", ""));

        service.delete("THU_KHO");

        verify(keycloak).deleteRole("THU_KHO");
        verify(rolePermissions).deleteByRoleName("THU_KHO");
        verify(permissionService).evictCache();
    }
}
