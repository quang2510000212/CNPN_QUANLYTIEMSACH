# Cài đặt và triển khai

Tài liệu cho hệ thống Thư viện RBAC (Spring Boot + ReactJS + Keycloak + PostgreSQL).

## 1. Yêu cầu phần mềm

| Phần mềm | Phiên bản | Ghi chú |
|---|---|---|
| JDK | 21 | Temurin/OpenJDK |
| Maven | 3.9+ | |
| Node.js | 20+ | kèm npm |
| Docker + Docker Compose | Docker 24+ | chạy PostgreSQL, Keycloak, Mailpit; Testcontainers cũng cần Docker |
| Git | bất kỳ | |

Cổng dùng: 5432 (PostgreSQL), 8080 (Keycloak), 8081 (API), 5173 (frontend dev), 8025/1025 (Mailpit).

## 2. Chạy local từng bước

1. Lấy mã nguồn: `git clone <repo> && cd cnpn_quanlytiemsach`
2. Bật hạ tầng: `docker compose -f infra/docker-compose.yml up -d`. Đợi Keycloak sẵn sàng (khoảng 30-60 giây): mở `http://localhost:8080/realms/thu-vien/.well-known/openid-configuration` thấy JSON là được. Realm `thu-vien` được import tự động.
3. Chạy backend: `cd backend && mvn spring-boot:run`. Flyway tự tạo bảng và nạp dữ liệu mẫu. Swagger: `http://localhost:8081/swagger-ui.html`, kiểm tra: `http://localhost:8081/actuator/health`.
4. Chạy frontend: `cd frontend && npm install && npm run dev`, mở `http://localhost:5173`.
5. Chạy kiểm thử: `cd backend && mvn verify` (unit test + integration test dùng Testcontainers, cần Docker; báo cáo coverage ở `backend/target/site/jacoco/index.html`).
6. Chạy API test: `npx newman run tests/postman/thu-vien.postman_collection.json -e tests/postman/thu-vien.local.postman_environment.json` (cần bước 2 và 3).

## 2a. Môi trường demo local chạy bằng 1 lệnh

Yêu cầu Docker Compose ≥ 2.20. Tại thư mục gốc repo: `docker compose up -d --build` (file `docker-compose.yml` dùng `include` để nạp `infra/docker-compose.yml` và thêm service `backend`, `frontend`). Mở `http://localhost:5173`; API `http://localhost:8081`, Keycloak `http://localhost:8080`, Mailpit `http://localhost:8025`. Dừng: `docker compose down` (thêm `-v` để xóa dữ liệu). Log: `docker compose logs -f backend`.

Về issuer/JWKS: trình duyệt đăng nhập qua `http://localhost:8080` nên token có `iss` là `http://localhost:8080/realms/thu-vien` (Keycloak đặt `KC_HOSTNAME` cố định). Trong container, `localhost` là chính container nên backend lấy khóa công khai (JWKS) qua `http://keycloak:8080` (biến `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI`), còn `KEYCLOAK_ISSUER` chỉ dùng để kiểm tra claim `iss`. Cấu hình này chỉ dành cho demo local, không dùng cho production.

## 3. Biến môi trường

### Backend (`backend/src/main/resources/application.yml`)

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `SERVER_PORT` | 8081 | Cổng API |
| `DB_URL` | `jdbc:postgresql://localhost:5432/thuvien` | Chuỗi kết nối PostgreSQL |
| `DB_USERNAME` / `DB_PASSWORD` | `thuvien` / `thuvien` | Tài khoản DB |
| `KEYCLOAK_ISSUER` | `http://localhost:8080/realms/thu-vien` | Phải khớp trường `iss` của token |
| `KEYCLOAK_URL` | `http://localhost:8080` | Backend gọi Admin API |
| `KEYCLOAK_ADMIN_CLIENT_SECRET` | `dev-only-change-me` | Secret client `thuvien-backend-admin` |
| `CORS_ORIGINS` | `http://localhost:5173` | Origin của frontend, cách nhau bằng dấu phẩy |
| `MAIL_HOST` / `MAIL_PORT` / `MAIL_FROM` | `localhost` / `1025` / `noreply@thuvien.local` | SMTP gửi email nhắc hạn |
| `UPLOAD_DIR` | `uploads` | Thư mục lưu ảnh bìa |

### Frontend (Vite, đọc lúc build; xem `frontend/.env.example` nếu có)

| Biến | Mặc định |
|---|---|
| `VITE_API_URL` | `http://localhost:8081` |
| `VITE_KEYCLOAK_URL` | `http://localhost:8080` |
| `VITE_KEYCLOAK_REALM` | `thu-vien` |
| `VITE_KEYCLOAK_CLIENT_ID` | `thuvien-frontend` |

## 4. Tài khoản demo (chỉ dev)

| Vai trò | Tên đăng nhập | Mật khẩu |
|---|---|---|
| ADMIN | `admin1` | `Admin@123` |
| LIBRARIAN (thủ thư) | `thuthu1` | `Thuthu@123` |
| READER (độc giả) | `docgia1` | `Docgia@123` |
| Keycloak console (`http://localhost:8080`) | `admin` | `admin` |

Client `thuvien-api-test` (secret `dev-only-test-secret`) bật password grant cho Newman. **Chỉ dùng dev/CI**, xóa client này và đổi mọi mật khẩu/secret trên server thật.

## 5. Triển khai bằng Docker Compose trên VPS

Yêu cầu: VPS Linux 2 vCPU / 4 GB RAM trở lên, Docker + Docker Compose, 3 tên miền (web, API, Keycloak) trỏ về VPS, reverse proxy HTTPS (Caddy hoặc Nginx).

1. Cài Docker, clone repo lên VPS.
2. `cp infra/.env.prod.example infra/.env` rồi sửa: mật khẩu DB, mật khẩu admin Keycloak, `KEYCLOAK_ADMIN_CLIENT_SECRET`, `KEYCLOAK_PUBLIC_URL`, `API_PUBLIC_URL`, `WEB_PUBLIC_URL`, SMTP.
3. Sửa `infra/keycloak/realm-thu-vien.json` trước lần import đầu: đổi `secret` của `thuvien-backend-admin` cho trùng `KEYCLOAK_ADMIN_CLIENT_SECRET`, xóa client `thuvien-api-test`, xóa hoặc đổi mật khẩu 3 user demo, thêm `WEB_PUBLIC_URL` vào `redirectUris`, `webOrigins`, `post.logout.redirect.uris` của `thuvien-frontend`.
4. Chạy: `docker compose -f infra/docker-compose.prod.yml --env-file infra/.env up -d --build`. Thêm `--profile mail` nếu muốn dùng Mailpit thử email.
5. Cấu hình reverse proxy: `WEB_PUBLIC_URL` về `localhost:3000`, `API_PUBLIC_URL` về `localhost:8081`, `KEYCLOAK_PUBLIC_URL` về `localhost:8080`, có header `X-Forwarded-*`. Chỉ mở cổng 80/443 ra ngoài.
6. Kiểm tra: `curl https://<api>/actuator/health` trả `UP`, đăng nhập thử trên web.

Lưu ý: `frontend/Dockerfile` build Vite rồi phục vụ bằng nginx cổng 80 (`frontend/nginx.conf`, SPA fallback), nhận build arg `VITE_*` (nhúng lúc build). Triển khai Vercel: dùng `frontend/vercel.json`, đặt các biến `VITE_*` trong Project Settings. Cập nhật: `git pull && docker compose ... up -d --build`. Sao lưu: volume `pgdata` (`docker compose exec postgres pg_dump -U thuvien thuvien > backup.sql`) và `uploads`.

## 6. Triển khai lên Render/Railway + Vercel/Netlify

- Cơ sở dữ liệu: PostgreSQL managed (Render/Railway/Neon). Keycloak cần database riêng tên `keycloak`.
- Keycloak: chạy bằng image `quay.io/keycloak/keycloak:26.0` (Render/Railway dạng Docker service), lệnh `start --import-realm`, biến `KC_HOSTNAME`, `KC_HTTP_ENABLED=true`, `KC_PROXY_HEADERS=xforwarded`, `KC_DB*`, `KC_BOOTSTRAP_ADMIN_*`; mount hoặc nhúng realm JSON.
- Backend (Render/Railway, Docker, root `backend/`, Dockerfile `backend/Dockerfile`): biến `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KEYCLOAK_ISSUER` (= `<KEYCLOAK_PUBLIC_URL>/realms/thu-vien`), `KEYCLOAK_URL`, `KEYCLOAK_ADMIN_CLIENT_SECRET`, `CORS_ORIGINS` (= URL Vercel/Netlify), `MAIL_*`, `SERVER_PORT` (bằng `PORT` của nền tảng nếu họ bắt buộc). Health check path: `/actuator/health`. Ổ đĩa `uploads` cần persistent disk, nếu không ảnh bìa mất khi redeploy.
- Frontend (Vercel/Netlify, thư mục `frontend`, build `npm run build`, output `dist`): biến `VITE_API_URL`, `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM`, `VITE_KEYCLOAK_CLIENT_ID`. Bật rewrite mọi đường dẫn về `index.html` (SPA).
- Redirect URI trong client `thuvien-frontend` (Keycloak Admin Console): Valid redirect URIs `https://<web>/*`, Web origins `https://<web>`, Valid post logout redirect URIs `https://<web>/*`. Thêm cả domain preview nếu cần.

## 7. Xử lý sự cố

| Triệu chứng | Nguyên nhân thường gặp và cách xử lý |
|---|---|
| Backend báo 401 dù đã đăng nhập | `KEYCLOAK_ISSUER` không khớp `iss` trong token (khác host/http-https). Đặt đúng URL công khai. |
| Frontend lỗi CORS | `CORS_ORIGINS` thiếu origin của web (đúng scheme, host, port, không có `/` cuối). |
| Keycloak: "Invalid redirect uri" | Thêm URL web vào Valid redirect URIs của client `thuvien-frontend`. |
| Backend không khởi động, lỗi kết nối DB | PostgreSQL chưa healthy hoặc sai `DB_URL`. `docker compose ps` và xem log. |
| Flyway báo checksum/validate lỗi | Không sửa file migration đã chạy; dev có thể reset: `docker compose -f infra/docker-compose.yml down -v`. |
| Realm không được import | Keycloak chỉ import khi realm chưa tồn tại; xóa volume DB rồi chạy lại. |
| `mvn verify` lỗi Testcontainers "client version 1.32 is too old" | Docker Engine mới: `echo 'api.version=1.44' > ~/.docker-java.properties`. |
| Test lỗi "Could not find a valid Docker environment" | Docker chưa chạy hoặc user không có quyền: `sudo usermod -aG docker $USER` rồi đăng nhập lại. |
| Cổng 5432/8080/8081 đã bị chiếm | Tắt tiến trình đang dùng hoặc đổi mapping cổng trong compose. |
| Email nhắc hạn không gửi | Kiểm tra `MAIL_HOST/MAIL_PORT`; ở dev xem hộp thư tại `http://localhost:8025`. |
| Ảnh bìa mất sau khi redeploy | Mount volume/persistent disk cho `UPLOAD_DIR`. |
