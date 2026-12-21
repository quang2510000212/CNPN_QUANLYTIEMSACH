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

## Phân công

| Thành viên | Vai trò | Label Jira |
|---|---|---|
| … | BA/PO | `role-ba-po` |
| … | UI-UX/Frontend | `role-frontend` |
| … | Backend/API | `role-backend` |
| … | Database/DevOps | `role-db-devops` |
| … | Tester/QA | `role-tester-qa` |

## Quản lý dự án

- Jira: https://hutech-team-zrrxvogn.atlassian.net – project **KAN**, đã có 11 epic (KAN-4 → KAN-14), 38 user story (KAN-15 → KAN-52), 109 sub-task tách riêng `[BE]`, `[FE]`, `[DEVOPS]`, `[QA]`, `[BA]` (KAN-53 → KAN-161)
- Lọc việc theo mảng: `labels = role-backend`, `labels = role-frontend`, … ; theo tuần: `labels = tuan-3`
- GitHub ↔ Jira: ứng dụng GitHub for Jira, commit/nhánh/PR ghi mã `KAN-xx`
- Hướng dẫn chi tiết: [docs/huong-dan-github-jira.md](docs/huong-dan-github-jira.md)
- Lý do chọn đề tài: [docs/00-phan-tich-chon-de-tai.md](docs/00-phan-tich-chon-de-tai.md)
- Tài liệu phân tích – thiết kế (khảo sát, SRS, use case, kiến trúc, ma trận quyền): [docs/analysis/README.md](docs/analysis/README.md)
- Tài liệu kiểm thử (test plan, test case theo module, kết quả kiểm thử): [docs/testing/README.md](docs/testing/README.md)

## Tài liệu

| Thư mục / tệp | Nội dung |
|---|---|
| [docs/analysis](docs/analysis/README.md) | Khảo sát, actor, quy trình, SRS (v1.0), use case, kiến trúc, ma trận quyền |
| [docs/testing](docs/testing/README.md) | Test plan, 258 test case, truy vết, kết quả kiểm thử |
| [docs/slides](docs/slides/noi-dung-slide.md) | Nội dung slide bảo vệ và câu hỏi phản biện dự kiến |
| [docs/trien-khai.md](docs/trien-khai.md) | Cài đặt, biến môi trường, Docker, triển khai |
| [docs/api-contract.md](docs/api-contract.md) | Hợp đồng API giữa frontend và backend |

## Trạng thái (2026-12-21)

- **Chức năng**: toàn bộ nghiệp vụ backend và frontend đã hoàn thành (xác thực, RBAC động, sách, độc giả, mượn trả, phạt, đặt trước, gia hạn, báo cáo, thông báo, gợi ý sách).
- **Frontend**: 283 test Vitest đạt (26 tệp); coverage dòng 100% cho `auth`, `api`, `utils`, `hooks`.
- **Backend**: đã viết 57 lớp test (395 `@Test`) và integration test Testcontainers, nhưng **chưa được build và chạy thật**; chờ lần chạy đầu của GitHub Actions.
- **Chưa làm**: triển khai trực tuyến, kiểm thử thủ công 258 test case, video demo.

## Kế hoạch 8 tuần

| Tuần | Nội dung | Epic |
|---|---|---|
| 1 | Khảo sát nghiệp vụ, SRS, use case, thiết lập GitHub/Jira | EP-01 |
| 2 | ERD, kiến trúc, API contract, ma trận quyền, UI/UX, khung dự án | EP-02 |
| 3 | Đăng nhập, phân quyền vai trò, CRUD sách và độc giả | EP-03, EP-04, EP-05 |
| 4 | Mượn – trả – phạt, đặt trước, gia hạn, tìm kiếm, import/export | EP-06, EP-07 |
| 5 | Dashboard, báo cáo PDF/Excel, nhắc hạn, audit log, gợi ý sách | EP-08, EP-09 |
| 6 | Unit/integration/manual test, sửa lỗi | EP-10 |
| 7 | Triển khai demo, tối ưu giao diện, tài liệu | EP-11 |
| 8 | Slide, video demo, bảo vệ, nộp | EP-11 |

## Sản phẩm nộp

1. Source code GitHub (release `v1.0.0`)
2. Tài liệu SRS
3. Thiết kế CSDL/ERD
4. Test case
5. Báo cáo triển khai
6. Slide demo
7. Video demo ngắn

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
