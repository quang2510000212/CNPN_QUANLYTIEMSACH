package vn.edu.hutech.thuvien.admin.keycloak;

/** Không gọi được Keycloak Admin API (mất kết nối, lỗi xác thực, lỗi 5xx). */
public class KeycloakAdminException extends RuntimeException {

    public KeycloakAdminException(String message, Throwable cause) {
        super(message, cause);
    }
}
