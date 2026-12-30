# CNPN_QUANLYTIEMSACH 

Đồ án Công nghệ phần mềm – Mã đề tài **LV23-038** – Nhóm 5 sinh viên – 8 tuần.

Website quản lý thư viện với nghiệp vụ trọng tâm là **phân quyền vai trò động (RBAC)**: đăng nhập qua Keycloak, Admin tạo vai trò và gán quyền trên ma trận; mọi API (Spring Security) và giao diện (ReactJS) kiểm tra quyền. Nghiệp vụ thư viện gồm quản lý sách, độc giả, mượn – trả, đặt trước, gia hạn, phạt trễ hạn; có dashboard, báo cáo PDF/Excel, nhắc hạn trả và gợi ý sách.

## Vai trò người dùng

| Vai trò | Chức năng chính |
|---|---|
| Khách | Tra cứu sách |
| Độc giả | Tra cứu, đặt trước, gia hạn, xem lịch sử mượn và tiền phạt, nhận gợi ý sách |
| Thủ thư | Quản lý sách, độc giả, lập phiếu mượn/trả, thu phạt, import/export, báo cáo |
| Admin | Quản lý người dùng, vai trò và quyền, nhật ký hoạt động, dashboard |

## Công nghệ đề xuất

| Thành phần | Công nghệ |
|---|---|
| Frontend | ReactJS (Vite, Ant Design, React Router, Axios, keycloak-js) |
| Backend/API | Spring Boot 3 (Web, Data JPA, Validation, Security OAuth2 Resource Server, springdoc OpenAPI) |
| Database | PostgreSQL + Flyway |
| Identity Provider | Keycloak (realm `thu-vien`, OIDC Authorization Code + PKCE, realm roles ADMIN / LIBRARIAN / READER) |
| Báo cáo | Apache POI (Excel), JasperReports / OpenPDF (PDF) |
| Kiểm thử | JUnit 5, Mockito, Testcontainers, JaCoCo (BE); Vitest + React Testing Library (FE); Postman/Newman |
| DevOps | Docker Compose, GitHub Actions, Vercel/Netlify (FE), Render/Railway/VPS (BE + PostgreSQL + Keycloak) |

### Phân quyền với Keycloak

- Keycloak lo **xác thực**: đăng nhập, đăng ký, quên mật khẩu, khóa khi nhập sai nhiều lần, cấp JWT.
- **Vai trò** là realm role trong Keycloak; Admin quản lý vai trò và người dùng ngay trong ứng dụng qua Keycloak Admin API.
- **Quyền chi tiết** (BOOK_CREATE, LOAN_CREATE, ROLE_MANAGE…) lưu ở bảng `role_permissions` trong PostgreSQL. Spring Boot đọc vai trò trong token, ánh xạ thành quyền và kiểm tra bằng `@PreAuthorize`. ReactJS lấy danh sách quyền để ẩn/hiện menu và nút.


## Cấu trúc repo

```
backend/    Spring Boot 3 (Java 21, Maven) – REST API, Spring Security Resource Server, Flyway
frontend/   ReactJS (Vite, Ant Design, React Router, Axios, keycloak-js)
infra/      docker-compose.yml: PostgreSQL 16 + Keycloak 26 (import realm thu-vien)
docs/       Phân tích chọn đề tài, hướng dẫn GitHub + Jira, docs/analysis, docs/testing, docs/slides, trien-khai.md
jira/       Backlog dự phòng (đã có trên Jira, không import lại)
tools/      Script tạo issue GitHub từ backlog
.claude/    Skill quy trình làm việc cho Claude (kan-jira-github-workflow)
```

## Chạy dự án

### Chạy nhanh bằng 1 lệnh (Docker)

Yêu cầu: Docker Desktop/Engine có Docker Compose ≥ 2.20.

```bash
docker compose up -d --build
```

- Frontend: http://localhost:5173
- API: http://localhost:8081 (Swagger: `/swagger-ui.html`)
- Keycloak: http://localhost:8080 (`admin / admin`)
- Mailpit: http://localhost:8025

Lần đầu build lâu vì phải tải Maven/npm dependencies. Xem log: `docker compose logs -f backend`. Dừng: `docker compose down`; dừng và xóa dữ liệu: `docker compose down -v`. Nếu đang chạy `npm run dev` hoặc `mvn spring-boot:run` thì cổng 5173/8081 sẽ trùng, hãy tắt trước. Nếu trước đó đã chạy `docker compose -f infra/docker-compose.yml up` thì chạy `docker compose -f infra/docker-compose.yml down` trước để tránh trùng tên container (dữ liệu của hai cách chạy nằm ở hai volume riêng).

### Chạy để phát triển

```bash
docker compose -f infra/docker-compose.yml up -d  # PostgreSQL :5432, Keycloak :8080 (import realm thu-vien)
cd backend && mvn spring-boot:run         # API :8081, Swagger /swagger-ui.html, Flyway tự migrate
cd frontend && npm install && npm run dev # ReactJS :5173
```

Tài khoản dev trong realm `thu-vien` (chỉ dùng ở máy local): `admin1 / Admin@123` (ADMIN), `thuthu1 / Thuthu@123` (LIBRARIAN), `docgia1 / Docgia@123` (READER). Keycloak admin console: http://localhost:8080 (`admin / admin`).

Link demo: _(chưa triển khai trực tuyến)_
