# 07. Kiến trúc, triển khai và luồng OIDC

Ticket KAN-68, user story US-02.2. Nội dung theo mã nguồn `backend/src/main/java/vn/edu/hutech/thuvien`, `infra/docker-compose*.yml`, `infra/keycloak/realm-thu-vien.json` và `docs/trien-khai.md`.

## 1. Kiến trúc tổng thể

```mermaid
flowchart LR
    U["Người dùng<br/>trình duyệt"]
    subgraph FE["Frontend"]
        SPA["ReactJS SPA<br/>Vite, Ant Design, keycloak-js"]
    end
    subgraph BE["Backend"]
        API["Spring Boot 3 REST API<br/>OAuth2 Resource Server"]
    end
    KC["Keycloak 26<br/>realm thu-vien"]
    DB[("PostgreSQL 16<br/>database thuvien")]
    KDB[("PostgreSQL<br/>database keycloak")]
    SMTP["SMTP<br/>Mailpit ở dev"]
    FS[["Thư mục uploads<br/>ảnh bìa"]]

    U --> SPA
    SPA -->|"1. Đăng nhập OIDC PKCE"| KC
    SPA -->|"2. REST + Bearer JWT"| API
    API -->|"JWKS, kiểm tra issuer"| KC
    API -->|"Admin REST API<br/>client thuvien-backend-admin"| KC
    API -->|"JDBC, Flyway"| DB
    KC --> KDB
    API -->|"email nhắc hạn"| SMTP
    KC -->|"email đặt lại mật khẩu"| SMTP
    API --> FS
```

| Thành phần | Công nghệ | Trách nhiệm |
|---|---|---|
| Frontend | ReactJS (Vite), Ant Design, React Router, Axios, keycloak-js | Giao diện, route guard theo quyền, gọi API kèm Bearer token |
| Backend | Java 21, Spring Boot 3, Spring Security, Spring Data JPA, springdoc | Nghiệp vụ, kiểm tra quyền, truy cập DB, gọi Keycloak Admin API, job nền |
| PostgreSQL | PostgreSQL 16, Flyway | Dữ liệu nghiệp vụ và ma trận quyền (`permissions`, `role_permissions`); Keycloak dùng database riêng `keycloak` |
| Keycloak | Keycloak 26 | Định danh, mật khẩu, realm role, đăng ký, quên mật khẩu, brute-force, sự kiện đăng nhập |
| SMTP | Mailpit (dev), SMTP thật (prod) | Nhận và gửi email |

## 2. Kiến trúc phân lớp của backend

Mã chia theo module nghiệp vụ; mỗi module có các gói `web` (controller, DTO yêu cầu), `service`, `repository`, `entity`. Gói `common`, `config`, `security`, `audit` là hạ tầng dùng chung.

```mermaid
flowchart TD
    subgraph Client["Client"]
        REQ["HTTP request + Bearer JWT"]
    end
    subgraph SEC["Lớp bảo mật (config, security)"]
        F1["Security filter chain<br/>BearerTokenAuthenticationFilter"]
        F2["KeycloakJwtConverter"]
        F3["PermissionService<br/>cache rolePermissions"]
        F4["JsonSecurityHandlers<br/>401, 403 dạng JSON"]
    end
    subgraph WEB["Lớp web (controller)"]
        C1["@PreAuthorize hasAuthority"]
        C2["GlobalExceptionHandler<br/>ApiError"]
    end
    subgraph SVC["Lớp service"]
        S1["catalog, reader, loan,<br/>report, dashboard, notification, admin"]
        S2["@Audited<br/>AuditAspect AOP"]
    end
    subgraph REP["Lớp repository và entity"]
        R1["Spring Data JPA<br/>Specification"]
    end
    subgraph JOB["Bộ lập lịch @Scheduled"]
        J1["DueReminderJob 07:00"]
        J2["ReservationExpiryService 00:05"]
        J3["KeycloakLoginEventJob mỗi 5 phút"]
    end
    DBX[("PostgreSQL")]
    KCX["Keycloak Admin API"]

    REQ --> F1 --> F2 --> F3
    F3 --> DBX
    F1 -.->|"lỗi xác thực"| F4
    F2 --> C1
    C1 --> S1
    C1 -.->|"AccessDenied"| F4
    S1 --> R1 --> DBX
    S1 -.-> S2
    S2 --> DBX
    S1 -->|"RestClient"| KCX
    J1 --> S1
    J2 --> S1
    J3 --> KCX
    J3 --> S2
    S1 -.->|"lỗi nghiệp vụ"| C2
```

| Gói | Nội dung |
|---|---|
| `config` | `SecurityConfig` (`@EnableMethodSecurity`, stateless, CORS, đường dẫn công khai), `CacheConfig`, `ClockConfig`, `SchedulingConfig` |
| `security` | `KeycloakJwtConverter` (realm role thành `ROLE_*` và quyền chi tiết), `PermissionService` (truy vấn `role_permissions`, cache), `JsonSecurityHandlers` |
| `web` | `MeController` (`/api/me/**`), `PublicController` |
| `admin` | Gói con `role`, `permission`, `user`, `keycloak` (`KeycloakAdminClient` gọi Admin REST API bằng RestClient) |
| `catalog` | Sách, bản sao, thể loại, tác giả, NXB, ảnh bìa, import/export Excel, gợi ý |
| `reader` | Hồ sơ độc giả, thẻ |
| `loan` | Mượn, trả, đặt trước và hàng đợi, gia hạn, phạt, quy định mượn, biên nhận PDF |
| `notification` | Thông báo trong ứng dụng, `DueReminderJob` gửi email |
| `report`, `dashboard` | Báo cáo PDF/Excel, số liệu dashboard |
| `audit` | `@Audited`, `AuditAspect` (AOP), `AuditLogService`, `KeycloakLoginEventJob` |
| `common` | `exception` (`BusinessException` 400, `NotFoundException` 404, `ConflictException` 409, `GlobalExceptionHandler`), `excel`, `pdf`, `web` (`PageResponse`) |

Quy ước: controller không chứa nghiệp vụ; nghiệp vụ và giao dịch (`@Transactional`) nằm ở service; entity JPA không trả thẳng ra API, dùng DTO (`*Response`).

## 3. Sơ đồ triển khai

### 3.1 Môi trường phát triển (`infra/docker-compose.yml`)

```mermaid
flowchart LR
    subgraph DEV["Máy lập trình viên"]
        BR["Trình duyệt"]
        VITE["Vite dev server<br/>:5173"]
        MVN["mvn spring-boot:run<br/>API :8081"]
        subgraph DC["Docker Compose"]
            PG[("postgres:16-alpine<br/>:5432")]
            KCD["keycloak:26.0 start-dev<br/>:8080, import realm"]
            MP["mailpit<br/>web :8025, SMTP :1025"]
        end
    end
    BR --> VITE
    BR --> KCD
    BR --> MVN
    MVN --> PG
    MVN --> KCD
    MVN --> MP
    KCD --> PG
    KCD --> MP
```

Chạy: `docker compose -f infra/docker-compose.yml up -d`, rồi `mvn spring-boot:run` (backend) và `npm run dev` (frontend).

### 3.1a Đóng gói container frontend

`frontend/Dockerfile` build hai giai đoạn: giai đoạn 1 (`node:20-alpine`) chạy `npm ci` và `npm run build`, các biến `VITE_API_URL`, `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM`, `VITE_KEYCLOAK_CLIENT_ID` được nhúng vào bundle lúc build qua `build-arg`; giai đoạn 2 chép thư mục build vào nginx. `frontend/nginx.conf` bật gzip, cache dài hạn cho `/assets/`, không cache `index.html` và `silent-check-sso.html`. Phương án Vercel dùng `frontend/vercel.json`. Backend có `backend/Dockerfile`. Chưa chạy `docker build` thật trong môi trường soạn tài liệu.

### 3.2 Môi trường production (`infra/docker-compose.prod.yml`)

```mermaid
flowchart TB
    INT["Internet<br/>HTTPS 443"]
    subgraph VPS["VPS Linux, Docker Compose"]
        PX["Reverse proxy HTTPS<br/>Caddy hoặc Nginx"]
        subgraph NET["Mạng Docker nội bộ"]
            FEC["frontend<br/>nginx phục vụ build Vite<br/>:3000 sang 80"]
            BEC["backend<br/>Spring Boot :8081<br/>volume uploads"]
            KCP["keycloak:26.0 start<br/>:8080"]
            PGP[("postgres:16<br/>volume pgdata")]
            MPC["mailpit<br/>profile mail, tùy chọn"]
        end
    end
    INT --> PX
    PX -->|"WEB_PUBLIC_URL"| FEC
    PX -->|"API_PUBLIC_URL"| BEC
    PX -->|"KEYCLOAK_PUBLIC_URL"| KCP
    BEC --> PGP
    BEC --> KCP
    KCP --> PGP
    BEC --> MPC
```

Container `frontend` là nginx phục vụ bản build Vite (SPA), không chứa mã phía máy chủ. Chỉ mở cổng 80/443 ra ngoài. Cấu hình bằng `infra/.env` (mật khẩu DB, mật khẩu admin Keycloak, `KEYCLOAK_ADMIN_CLIENT_SECRET`, `KEYCLOAK_PUBLIC_URL`, `API_PUBLIC_URL`, `WEB_PUBLIC_URL`, SMTP). Health check backend: `/actuator/health`. Phương án thay thế: Render/Railway cho backend, Keycloak, PostgreSQL và Vercel/Netlify cho frontend (xem `docs/trien-khai.md` mục 6).

## 4. Luồng đăng nhập OIDC Authorization Code + PKCE

```mermaid
sequenceDiagram
    autonumber
    actor U as Người dùng
    participant SPA as ReactJS SPA (keycloak-js)
    participant KC as Keycloak (realm thu-vien)
    participant API as Spring Boot API

    U->>SPA: Mở website, chọn Đăng nhập
    SPA->>SPA: Sinh code_verifier, tính code_challenge (S256)
    SPA->>KC: GET /auth?response_type=code&client_id=thuvien-frontend&code_challenge&redirect_uri
    KC->>U: Hiển thị form đăng nhập
    U->>KC: Nhập tên đăng nhập và mật khẩu
    KC->>KC: Xác thực, kiểm tra brute-force
    KC-->>SPA: Redirect về redirect_uri kèm code
    SPA->>KC: POST /token (code, code_verifier)
    KC->>KC: Kiểm tra code_verifier khớp code_challenge
    KC-->>SPA: access_token (JWT, 300 giây), refresh_token
    SPA->>API: GET /api/me (Authorization: Bearer access_token)
    API-->>SPA: id, username, roles, permissions, readerId
    SPA-->>U: Hiển thị giao diện theo quyền
    Note over SPA,KC: Access token gần hết hạn: SPA dùng refresh_token để lấy token mới
    U->>SPA: Đăng xuất
    SPA->>KC: Đăng xuất phiên SSO (post logout redirect)
```

## 5. Luồng gọi API có kiểm tra quyền

```mermaid
sequenceDiagram
    autonumber
    participant SPA as ReactJS SPA
    participant F as Security filter chain
    participant KC as Keycloak (JWKS)
    participant CV as KeycloakJwtConverter
    participant PS as PermissionService
    participant DB as PostgreSQL
    participant CT as Controller (@PreAuthorize)
    participant SV as Service
    participant AU as AuditAspect

    SPA->>F: POST /api/loans (Bearer JWT)
    F->>KC: Lấy khóa công khai JWKS (có cache), kiểm tra chữ ký, iss, hạn dùng
    alt Token thiếu hoặc không hợp lệ
        F-->>SPA: 401 Chưa đăng nhập hoặc token không hợp lệ
    else Token hợp lệ
        F->>CV: convert(jwt)
        CV->>CV: Đọc realm_access.roles, bỏ default-roles, offline_access, uma_authorization
        CV->>PS: permissionsForRoles(roles)
        alt Chưa có trong cache rolePermissions
            PS->>DB: SELECT code FROM role_permissions JOIN permissions WHERE role_name IN (...)
            DB-->>PS: tập mã quyền
        end
        PS-->>CV: ví dụ LOAN_CREATE, BOOK_VIEW
        CV-->>F: JwtAuthenticationToken (ROLE_* và mã quyền)
        F->>CT: chuyển request
        CT->>CT: hasAuthority('LOAN_CREATE')
        alt Thiếu quyền
            CT-->>SPA: 403 Bạn không có quyền thực hiện thao tác này
        else Đủ quyền
            CT->>SV: LoanService.create(...)
            SV->>DB: Ghi phiếu mượn trong một giao dịch
            SV-->>AU: @Audited BORROW
            AU->>DB: Ghi audit_logs
            SV-->>CT: LoanResponse
            CT-->>SPA: 201 Created
        end
    end
    Note over PS,DB: Admin đổi ma trận quyền: PUT /api/admin/role-permissions/{role} xóa cache, lần gọi sau đọc lại từ DB
```

Điểm thiết kế: vai trò đến từ **token** (Keycloak), quyền chi tiết đến từ **PostgreSQL** (bảng `role_permissions`), nên đổi quyền chỉ cần sửa dữ liệu; cache chỉ xóa khi ma trận thay đổi. Vì quyền không nhúng trong token nên đổi quyền có hiệu lực ngay, không phải chờ token hết hạn.
