package vn.edu.hutech.thuvien.admin.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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

import vn.edu.hutech.thuvien.admin.keycloak.KeycloakAdminClient;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakRole;
import vn.edu.hutech.thuvien.admin.keycloak.KeycloakUser;
import vn.edu.hutech.thuvien.admin.role.RoleService;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    @Mock
    KeycloakAdminClient keycloak;

    @Mock
    RoleService roleService;

    @InjectMocks
    UserAdminService service;

    private static KeycloakUser user(String id, String username) {
        return new KeycloakUser(id, username, username + "@thuvien.local", "Ten", "Ho", true, 1_700_000_000_000L);
    }

    private static KeycloakRole role(String name) {
        return new KeycloakRole("id-" + name, name, "");
    }

    @Test
    void searchReturnsPageWithBusinessRolesOnly() {
        when(keycloak.countUsers("an", true)).thenReturn(21);
        when(keycloak.searchUsers("an", 20, 20, true)).thenReturn(List.of(user("u1", "an")));
        when(keycloak.getUserRealmRoles("u1"))
                .thenReturn(List.of(role("default-roles-thu-vien"), role("READER"), role("offline_access")));

        PageResponse<UserResponse> page = service.search(" an ", null, true, 1, 20);

        assertThat(page.totalElements()).isEqualTo(21);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.page()).isEqualTo(1);
        UserResponse u = page.content().get(0);
        assertThat(u.roles()).containsExactly("READER");
        assertThat(u.createdAt()).hasToString("2023-11-14T22:13:20Z");
        assertThat(u.enabled()).isTrue();
    }

    @Test
    void searchByRoleSortsAndPaginatesInMemory() {
        when(keycloak.listUsersByRole("LIBRARIAN", 0, 1000))
                .thenReturn(List.of(user("u2", "binh"), user("u3", "chi"), user("u1", "an")));
        when(keycloak.getUserRealmRoles("u3")).thenReturn(List.of(role("LIBRARIAN")));

        PageResponse<UserResponse> page = service.search(null, "LIBRARIAN", null, 1, 2);

        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.content()).extracting(UserResponse::username).containsExactly("chi");
        verify(keycloak, never()).searchUsers(any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), any());
    }

    @Test
    void searchByRoleAppliesKeywordFilter() {
        when(keycloak.listUsersByRole("LIBRARIAN", 0, 1000))
                .thenReturn(List.of(user("u2", "binh"), user("u1", "an")));
        when(keycloak.getUserRealmRoles("u2")).thenReturn(List.of(role("LIBRARIAN")));

        PageResponse<UserResponse> page = service.search("BINH", "LIBRARIAN", null, 0, 20);

        assertThat(page.content()).extracting(UserResponse::username).containsExactly("binh");
    }

    @Test
    void createMakesUserThenAssignsRoles() {
        KeycloakRole thuthu = role("LIBRARIAN");
        when(roleService.requireRole("LIBRARIAN")).thenReturn(thuthu);
        when(keycloak.createUser("thuthu2", "t2@x.vn", "A", "B", "Matkhau@123")).thenReturn("new-id");
        when(keycloak.getUser("new-id")).thenReturn(user("new-id", "thuthu2"));
        when(keycloak.getUserRealmRoles("new-id")).thenReturn(List.of(thuthu));

        UserResponse created = service.create("thuthu2", "t2@x.vn", "A", "B", "Matkhau@123", List.of("LIBRARIAN"));

        verify(keycloak).addUserRealmRoles("new-id", List.of(thuthu));
        assertThat(created.id()).isEqualTo("new-id");
        assertThat(created.roles()).containsExactly("LIBRARIAN");
    }

    @Test
    void createWithUnknownRoleFailsBeforeCreatingUser() {
        when(roleService.requireRole("KHONG_CO")).thenThrow(new NotFoundException("Không tìm thấy vai trò KHONG_CO"));

        assertThatThrownBy(() -> service.create("u", "u@x.vn", "A", "B", "Matkhau@123", List.of("KHONG_CO")))
                .isInstanceOf(NotFoundException.class);
        verify(keycloak, never()).createUser(any(), any(), any(), any(), any());
    }

    @Test
    void cannotDisableYourself() {
        assertThatThrownBy(() -> service.setEnabled("me", false, "me")).isInstanceOf(BusinessException.class);
        verify(keycloak, never()).setUserEnabled(any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void canDisableAnotherUser() {
        when(keycloak.getUser("other")).thenReturn(new KeycloakUser("other", "x", "x@x.vn", "", "", false, null));
        when(keycloak.getUserRealmRoles("other")).thenReturn(List.of());

        UserResponse result = service.setEnabled("other", false, "me");

        verify(keycloak).setUserEnabled("other", false);
        assertThat(result.enabled()).isFalse();
        assertThat(result.createdAt()).isNull();
    }

    @Test
    void canEnableYourself() {
        when(keycloak.getUser("me")).thenReturn(user("me", "me"));
        when(keycloak.getUserRealmRoles("me")).thenReturn(List.of());

        service.setEnabled("me", true, "me");

        verify(keycloak).setUserEnabled("me", true);
    }

    @Test
    @SuppressWarnings("unchecked")
    void setRolesAddsMissingAndRemovesExtraBusinessRolesOnly() {
        KeycloakRole reader = role("READER");
        KeycloakRole librarian = role("LIBRARIAN");
        when(roleService.requireRole("LIBRARIAN")).thenReturn(librarian);
        when(keycloak.getUserRealmRoles("u1"))
                .thenReturn(List.of(role("default-roles-thu-vien"), reader), List.of(librarian));
        when(keycloak.getUser("u1")).thenReturn(user("u1", "an"));

        UserResponse result = service.setRoles("u1", List.of("LIBRARIAN"));

        ArgumentCaptor<List<KeycloakRole>> added = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<KeycloakRole>> removed = ArgumentCaptor.forClass(List.class);
        verify(keycloak).addUserRealmRoles(org.mockito.ArgumentMatchers.eq("u1"), added.capture());
        verify(keycloak).removeUserRealmRoles(org.mockito.ArgumentMatchers.eq("u1"), removed.capture());
        assertThat(added.getValue()).containsExactly(librarian);
        assertThat(removed.getValue()).containsExactly(reader);
        assertThat(result.roles()).containsExactly("LIBRARIAN");
    }

    @Test
    void setRolesWithSameRolesDoesNotCallKeycloakMutations() {
        KeycloakRole reader = role("READER");
        when(roleService.requireRole("READER")).thenReturn(reader);
        when(keycloak.getUserRealmRoles("u1")).thenReturn(List.of(reader));
        when(keycloak.getUser("u1")).thenReturn(user("u1", "an"));

        service.setRoles("u1", List.of("READER"));

        verify(keycloak, never()).addUserRealmRoles(any(), anyList());
        verify(keycloak, never()).removeUserRealmRoles(any(), anyList());
    }

    @Test
    void resetPasswordSendsUpdatePasswordAction() {
        service.resetPassword("u1");

        verify(keycloak).executeActionsEmail("u1", List.of("UPDATE_PASSWORD"));
    }
}
