# Backend - Spring Boot (Java 21, Maven)

API cho "Website hỗ trợ hệ thống phân quyền vai trò trong thư viện". Keycloak cấp JWT, backend là OAuth2 Resource Server; ma trận quyền chi tiết lưu trong PostgreSQL (Flyway).

## Chạy local

```bash
docker compose -f infra/docker-compose.yml up -d   # PostgreSQL :5432, Keycloak :8080
cd backend
mvn spring-boot:run                                 # API http://localhost:8081
# profile dev (log chi tiết): SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

- Kiểm tra nhanh: `GET http://localhost:8081/api/public/ping`
- Swagger UI: http://localhost:8081/swagger-ui.html
- Test: `mvn verify` (báo cáo độ phủ: `target/site/jacoco/index.html`)

## Biến môi trường

| Biến | Mặc định | Ý nghĩa |
|------|----------|---------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/thuvien` | JDBC URL PostgreSQL |
| `DB_USERNAME` | `thuvien` | Tài khoản DB |
| `DB_PASSWORD` | `thuvien` | Mật khẩu DB |
| `KEYCLOAK_ISSUER` | `http://localhost:8080/realms/thu-vien` | Issuer của realm, dùng kiểm tra chữ ký JWT qua JWKS |
| `CORS_ORIGINS` | `http://localhost:5173` | Các origin được phép (phân tách bằng dấu phẩy) |
| `SERVER_PORT` | `8081` | Cổng API |

## Cấu trúc

- `config/` cấu hình Spring (Security, Cache)
- `security/` chuyển JWT Keycloak thành quyền, xử lý lỗi 401/403
- `web/` REST controller
- `src/main/resources/db/migration/` script Flyway (`V<n>__mo_ta.sql`)
