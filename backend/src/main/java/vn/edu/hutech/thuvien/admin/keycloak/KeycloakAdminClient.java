package vn.edu.hutech.thuvien.admin.keycloak;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;

/**
 * Gọi Keycloak Admin REST API bằng RestClient (không dùng keycloak-admin-client).
 * Token lấy bằng client_credentials của client thuvien-backend-admin, cache tới khi gần hết hạn.
 * Lỗi 404 -> NotFoundException, 409 -> ConflictException, lỗi khác -> KeycloakAdminException.
 */
@Component
public class KeycloakAdminClient {

    /** Làm mới token sớm hơn hạn này (giây). */
    private static final long TOKEN_SKEW_SECONDS = 30;

    private final RestClient tokenHttp;
    private final RestClient admin;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    private String accessToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public KeycloakAdminClient(
            @Value("${app.keycloak.server-url}") String serverUrl,
            @Value("${app.keycloak.realm}") String realm,
            @Value("${app.keycloak.admin-client-id}") String clientId,
            @Value("${app.keycloak.admin-client-secret}") String clientSecret) {
        this.tokenHttp = RestClient.builder().baseUrl(serverUrl).build();
        // mọi request tới Admin API tự gắn header Authorization: Bearer <token>
        this.admin = RestClient.builder()
                .baseUrl(serverUrl)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(token());
                    return execution.execute(request, body);
                })
                .build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    // ------------------------------------------------------------------ token

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(@JsonProperty("access_token") String accessToken,
                         @JsonProperty("expires_in") long expiresIn) {
    }

    private synchronized String token() {
        if (accessToken != null && Instant.now().isBefore(tokenExpiresAt.minusSeconds(TOKEN_SKEW_SECONDS))) {
            return accessToken;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        try {
            TokenResponse response = tokenHttp.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
            if (response == null || response.accessToken() == null) {
                throw new KeycloakAdminException("Keycloak không trả về access token", null);
            }
            accessToken = response.accessToken();
            tokenExpiresAt = Instant.now().plusSeconds(response.expiresIn());
            return accessToken;
        } catch (RestClientException e) {
            throw new KeycloakAdminException("Không lấy được token Keycloak Admin", e);
        }
    }

    private synchronized void clearToken() {
        accessToken = null;
        tokenExpiresAt = Instant.EPOCH;
    }

    /** Chạy một lời gọi Admin API và đổi lỗi HTTP sang ngoại lệ của ứng dụng. */
    private <T> T call(Supplier<T> action, String notFoundMessage, String conflictMessage) {
        try {
            return action.get();
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException(notFoundMessage != null ? notFoundMessage : "Không tìm thấy dữ liệu trên Keycloak");
        } catch (HttpClientErrorException.Conflict e) {
            throw new ConflictException(conflictMessage != null ? conflictMessage : "Dữ liệu đã tồn tại trên Keycloak");
        } catch (HttpClientErrorException.Unauthorized e) {
            clearToken(); // token có thể đã bị thu hồi, lần gọi sau lấy token mới
            throw new KeycloakAdminException("Keycloak từ chối token quản trị", e);
        } catch (RestClientException e) {
            throw new KeycloakAdminException("Không gọi được Keycloak Admin API", e);
        }
    }

    // --------------------------------------------------------------- vai trò

    public List<KeycloakRole> listRoles() {
        return call(() -> admin.get()
                .uri(u -> u.path("/admin/realms/{realm}/roles").queryParam("max", 1000).build(realm))
                .retrieve()
                .body(new ParameterizedTypeReference<List<KeycloakRole>>() { }), null, null);
    }

    public KeycloakRole getRole(String name) {
        return call(() -> admin.get()
                .uri("/admin/realms/{realm}/roles/{name}", realm, name)
                .retrieve()
                .body(KeycloakRole.class), "Không tìm thấy vai trò " + name, null);
    }

    public void createRole(String name, String description) {
        call(() -> admin.post()
                .uri("/admin/realms/{realm}/roles", realm)
                .contentType(MediaType.APPLICATION_JSON)
                .body(roleBody(name, description))
                .retrieve()
                .toBodilessEntity(), null, "Vai trò " + name + " đã tồn tại");
    }

    public void updateRole(String name, String description) {
        call(() -> admin.put()
                .uri("/admin/realms/{realm}/roles/{name}", realm, name)
                .contentType(MediaType.APPLICATION_JSON)
                .body(roleBody(name, description))
                .retrieve()
                .toBodilessEntity(), "Không tìm thấy vai trò " + name, null);
    }

    public void deleteRole(String name) {
        call(() -> admin.delete()
                .uri("/admin/realms/{realm}/roles/{name}", realm, name)
                .retrieve()
                .toBodilessEntity(), "Không tìm thấy vai trò " + name, null);
    }

    /** Người dùng đang có vai trò này (phân trang theo first/max). */
    public List<KeycloakUser> listUsersByRole(String role, int first, int max) {
        return call(() -> admin.get()
                .uri(u -> u.path("/admin/realms/{realm}/roles/{role}/users")
                        .queryParam("first", first).queryParam("max", max).build(realm, role))
                .retrieve()
                .body(new ParameterizedTypeReference<List<KeycloakUser>>() { }), "Không tìm thấy vai trò " + role, null);
    }

    private static Map<String, Object> roleBody(String name, String description) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("description", description == null ? "" : description);
        return body;
    }

    // ------------------------------------------------------------- người dùng

    public List<KeycloakUser> searchUsers(String search, int first, int max, Boolean enabled) {
        return call(() -> admin.get()
                .uri(u -> u.path("/admin/realms/{realm}/users")
                        .queryParamIfPresent("search", Optional.ofNullable(search))
                        .queryParamIfPresent("enabled", Optional.ofNullable(enabled))
                        .queryParam("first", first)
                        .queryParam("max", max)
                        .build(realm))
                .retrieve()
                .body(new ParameterizedTypeReference<List<KeycloakUser>>() { }), null, null);
    }

    public int countUsers(String search, Boolean enabled) {
        Integer count = call(() -> admin.get()
                .uri(u -> u.path("/admin/realms/{realm}/users/count")
                        .queryParamIfPresent("search", Optional.ofNullable(search))
                        .queryParamIfPresent("enabled", Optional.ofNullable(enabled))
                        .build(realm))
                .retrieve()
                .body(Integer.class), null, null);
        return count == null ? 0 : count;
    }

    public KeycloakUser getUser(String id) {
        return call(() -> admin.get()
                .uri("/admin/realms/{realm}/users/{id}", realm, id)
                .retrieve()
                .body(KeycloakUser.class), "Không tìm thấy người dùng", null);
    }

    /** Tạo người dùng với mật khẩu tạm (bắt đổi khi đăng nhập), trả về id lấy từ header Location. */
    public String createUser(String username, String email, String firstName, String lastName, String password) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("email", email);
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("enabled", true);
        body.put("emailVerified", true);
        body.put("credentials", List.of(Map.of("type", "password", "value", password, "temporary", true)));
        URI location = call(() -> admin.post()
                .uri("/admin/realms/{realm}/users", realm)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity()
                .getHeaders().getLocation(), null, "Tên đăng nhập hoặc email đã tồn tại");
        if (location == null) {
            throw new KeycloakAdminException("Keycloak không trả về id người dùng mới", null);
        }
        String path = location.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public void updateUser(String id, String email, String firstName, String lastName) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        putUser(id, body);
    }

    public void setUserEnabled(String id, boolean enabled) {
        putUser(id, Map.of("enabled", enabled));
    }

    private void putUser(String id, Map<String, Object> body) {
        call(() -> admin.put()
                .uri("/admin/realms/{realm}/users/{id}", realm, id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity(), "Không tìm thấy người dùng", "Email đã được dùng bởi tài khoản khác");
    }

    public List<KeycloakRole> getUserRealmRoles(String id) {
        return call(() -> admin.get()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, id)
                .retrieve()
                .body(new ParameterizedTypeReference<List<KeycloakRole>>() { }), "Không tìm thấy người dùng", null);
    }

    public void addUserRealmRoles(String id, List<KeycloakRole> roles) {
        call(() -> admin.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(roles)
                .retrieve()
                .toBodilessEntity(), "Không tìm thấy người dùng", null);
    }

    public void removeUserRealmRoles(String id, List<KeycloakRole> roles) {
        call(() -> admin.method(HttpMethod.DELETE)
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(roles)
                .retrieve()
                .toBodilessEntity(), "Không tìm thấy người dùng", null);
    }

    /** Gửi email yêu cầu người dùng thực hiện các hành động (ví dụ UPDATE_PASSWORD). */
    public void executeActionsEmail(String id, List<String> actions) {
        call(() -> admin.put()
                .uri("/admin/realms/{realm}/users/{id}/execute-actions-email", realm, id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(actions)
                .retrieve()
                .toBodilessEntity(), "Không tìm thấy người dùng", null);
    }

    // --------------------------------------------------------------- sự kiện

    /**
     * Sự kiện LOGIN và LOGIN_ERROR từ ngày của {@code from} (Keycloak chỉ lọc theo ngày yyyy-MM-dd,
     * người gọi tự lọc tiếp theo thời điểm chính xác).
     */
    public List<KeycloakEvent> listLoginEvents(Instant from) {
        String dateFrom = DateTimeFormatter.ISO_LOCAL_DATE.format(from.atOffset(ZoneOffset.UTC));
        return call(() -> admin.get()
                .uri(u -> u.path("/admin/realms/{realm}/events")
                        .queryParam("type", "LOGIN", "LOGIN_ERROR")
                        .queryParam("dateFrom", dateFrom)
                        .queryParam("max", 1000)
                        .build(realm))
                .retrieve()
                .body(new ParameterizedTypeReference<List<KeycloakEvent>>() { }), null, null);
    }
}
