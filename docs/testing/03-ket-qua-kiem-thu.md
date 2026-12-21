# 03. Tổng hợp test tự động và kết quả kiểm thử

Ticket **KAN-157**, user story US-10.1, US-10.2, US-10.4. Tài liệu ghi **số liệu thực tế đã đo** và đánh dấu rõ phần **chưa thực hiện**. Không có kết quả nào trong tài liệu này được suy đoán.

Ngày lập: 2026-12-13; cập nhật bản cuối 2026-12-21 (KAN-155, nhánh `feature/KAN-155-KAN-158-tai-lieu-cuoi-slide`, từ `develop` sau FE Wave 6). Số liệu frontend ở mục 1 và 3 là số đo lại ngày 2026-12-21.

## 1. Tóm tắt trạng thái

| Hạng mục | Trạng thái | Số liệu |
|---|---|---|
| Test tự động backend (JUnit 5, Mockito, MockMvc) | **Đã viết, chưa chạy ở môi trường soạn tài liệu**; chờ kết quả CI | 57 lớp, 395 phương thức `@Test` (thêm 1 `@ParameterizedTest`) |
| Integration test backend (Testcontainers) | **Chưa chạy** (môi trường không có Docker daemon) | 1 lớp `ThuVienApplicationIT`, 7 phương thức |
| Coverage backend (JaCoCo) | **Chưa đo**; sẽ lấy từ CI (`GITHUB_STEP_SUMMARY` và artifact `jacoco-report`) | — |
| Test tự động frontend (Vitest) | **Đã chạy: đạt** (2026-12-21) | 26 file, 283 test, 283 pass, 0 fail |
| Lint frontend (oxlint) | Đã chạy (2026-12-21): exit 0, không có cảnh báo hay lỗi in ra | 0 cảnh báo |
| Coverage frontend | **Đã đo** (`npm run test:coverage`, 2026-12-21) | All files: Statements 99,74%; Branches 96,35%; Functions 97,8%; Lines 100% |
| API test Newman | **Chưa chạy cục bộ**; chạy ở CI job `api-test` | 24 request trong 7 nhóm |
| Test case thủ công (file 10 đến 19) | **Chưa thực hiện** | 258 test case |
| Kiểm hiệu năng tra cứu (NFR-09) | **Chưa thực hiện** | — |

## 2. Test tự động backend (đếm từ mã nguồn)

Nguồn: `backend/src/test/java/vn/edu/hutech/thuvien`, đếm bằng `grep` dòng chú thích `@Test` (một dòng, không đối số). Tổng 57 lớp: 56 lớp `*Test.java` (Surefire) và 1 lớp `*IT.java` (Failsafe, Testcontainers).

| Gói | Số lớp | Số `@Test` | Các lớp |
|---|---:|---:|---|
| (gốc) | 1 | 7 | `ThuVienApplicationIT` |
| `admin` | 6 | 38 | `PermissionAdminControllerTest`, `PermissionMatrixServiceTest`, `RoleControllerTest`, `RoleServiceTest`, `UserAdminControllerTest`, `UserAdminServiceTest` |
| `audit` | 4 | 12 | `AuditAspectTest`, `AuditLogControllerTest`, `AuditLogServiceTest`, `KeycloakLoginEventJobTest` |
| `catalog` | 13 | 114 | `BookControllerTest`, `BookExcelControllerTest`, `BookExportServiceTest`, `BookImportServiceTest`, `BookSearchTest`, `BookServiceTest`, `CatalogItemControllerTest`, `CatalogItemServiceTest`, `CopyControllerTest`, `CopyServiceTest`, `CoverStorageTest`, `RecommendationControllerTest`, `RecommendationServiceTest` |
| `common` | 2 | 10 | `ExcelWriterTest`, `GlobalExceptionHandlerTest` |
| `dashboard` | 2 | 9 | `DashboardControllerTest`, `DashboardServiceTest` |
| `loan` | 17 | 130 | `ExportControllersTest`, `FineControllerTest`, `FineReceiptRendererTest`, `FineServiceTest`, `LoanControllerTest`, `LoanExportServiceTest`, `LoanRulesControllerTest`, `LoanRulesServiceTest`, `LoanServiceTest`, `MyLoanControllerTest`, `MyLoanServiceTest`, `ReservationControllerTest`, `ReservationExpiryServiceTest`, `ReservationQueueServiceTest`, `ReservationServiceTest`, `ReturnControllerTest`, `ReturnServiceTest` |
| `notification` | 3 | 14 | `DueReminderJobTest`, `NotificationControllerTest`, `NotificationServiceTest` |
| `reader` | 3 | 33 | `ReaderControllerTest`, `ReaderManagementServiceTest`, `ReaderServiceTest` |
| `report` | 2 | 12 | `ReportControllerTest`, `ReportServiceTest` |
| `security` | 2 | 6 | `KeycloakJwtConverterTest`, `PermissionServiceTest` |
| `web` | 2 | 10 | `MeControllerTest`, `PublicControllerTest` |
| **Tổng** | **57** | **395** | cộng 1 phương thức `@ParameterizedTest` |

Phân loại: 56 lớp unit test (service dùng Mockito, controller dùng MockMvc với `jwt()` để kiểm 401/403/400/409) và 1 lớp integration test dùng Testcontainers (Flyway V1 đến V6, dữ liệu mẫu, luồng mượn rồi trả trễ sinh phạt, truy cập ẩn danh).

### 2.1 Trạng thái chạy backend

**Chưa chạy được ở môi trường soạn tài liệu** (không có Docker daemon nên không chạy được `ThuVienApplicationIT`; chưa chạy `mvn verify`). Tính đến 2026-12-21, **workflow GitHub Actions chưa chạy lần nào**, nên số test pass/fail và coverage của backend **chưa có**. Cách lấy số liệu thật:

1. Mở GitHub Actions, workflow `CI`, job `Backend (Spring Boot)`; bước `Build, unit test, integration test, coverage` chạy `mvn -B verify`.
2. Số test: mục `Tests run: N, Failures: F, Errors: E, Skipped: S` cuối log; báo cáo ở `backend/target/surefire-reports` và `failsafe-reports`.
3. Coverage: bảng "Coverage JaCoCo (backend)" ở phần tóm tắt job và artifact `jacoco-report`; đối chiếu mục tiêu NFR-25 (lớp service từ 70%).

Bảng cập nhật khi có kết quả CI (để trống đến khi có số liệu thật):

| Ngày | Commit | Lần chạy CI | Tests run | Failures | Errors | Skipped | Line coverage | Ghi chú |
|---|---|---|---:|---:|---:|---:|---:|---|
| | | | | | | | | |

## 3. Test tự động frontend

### 3.1 Kết quả chạy thật (bản cuối, 2026-12-21)

Lệnh: `cd frontend && npm ci && npx vitest --run` (Vitest 5.1.2) trên nhánh `feature/KAN-155-KAN-158-tai-lieu-cuoi-slide`.

| Chỉ số | Kết quả |
|---|---|
| Test Files | **26 passed (26)** |
| Tests | **283 passed (283)** |
| Thời gian | 83,66 giây |
| Lint (`npx oxlint`) | exit 0, không có cảnh báo in ra |

So với bản 2026-12-13 (18 file, 157 test), FE Wave 6 thêm 8 tệp và 126 test (hook `useAsync`, `PageState`, responsive, bổ sung cho `api`, `auth`, `hooks`, `utils`). Lỗi không ổn định `window is not defined` ghi nhận ở lần chạy ngày 2026-12-13 đã được xử lý bằng `src/test/guardLateWork.js` (KAN-149); lần chạy này không có lỗi chưa bắt.

### 3.2 Coverage frontend

Lệnh: `cd frontend && npm run test:coverage` (Vitest + `@vitest/coverage-v8`), chạy ngày 2026-12-21, cùng 283 test đạt.

| Ngày | Statements | Branches | Functions | Lines |
|---|---:|---:|---:|---:|
| 2026-12-21 (dòng "All files") | 99,74% | 96,35% | 97,8% | 100% |

Phạm vi đo (`frontend/vite.config.js`): chỉ `src/auth`, `src/api`, `src/utils`, `src/hooks`; **không** gồm các trang và component giao diện. Con số "All files" vì vậy chỉ phản ánh lớp logic dùng chung, không phải toàn bộ frontend.

Chưa thực hiện: `npm run build` (Vite build) trong phiên soạn tài liệu này; job CI `Frontend (ReactJS)` sẽ chạy.

## 4. Kết quả test thủ công

Có **258 test case** trong 10 file (xem [02-test-case-tong-hop.md](02-test-case-tong-hop.md)). **Chưa thực hiện** vòng chạy thủ công nào; toàn bộ ở trạng thái "Chưa chạy".

### 4.1 Bảng tổng hợp theo vòng (điền sau mỗi vòng)

| Module (file) | Tổng TC | Pass | Fail | Blocked | Chưa chạy |
|---|---:|---:|---:|---:|---:|
| Đăng nhập (10) | 21 | | | | 21 |
| Ma trận quyền (11) | 23 | | | | 23 |
| Người dùng (12) | 22 | | | | 22 |
| Truy cập trái phép (13) | 24 | | | | 24 |
| Đầu sách (14) | 31 | | | | 31 |
| Độc giả (15) | 20 | | | | 20 |
| Quy tắc mượn (16) | 40 | | | | 40 |
| Tính phạt (17) | 28 | | | | 28 |
| Tìm kiếm (18) | 24 | | | | 24 |
| Báo cáo (19) | 25 | | | | 25 |
| **Tổng** | **258** | | | | **258** |

### 4.2 Mẫu bảng ghi kết quả từng test case

Mỗi vòng chạy tạo một bảng (hoặc bảng tính) theo mẫu sau. Mã Bug là mã issue Jira loại Bug (mục 5).

| Mã TC | Ngày chạy | Người chạy | Phiên bản (commit hoặc build) | Môi trường | Kết quả (Pass/Fail/Blocked) | Mã Bug | Ghi chú, bằng chứng (ảnh, log) |
|---|---|---|---|---|---|---|---|
| TC-AUTH-01 | 2026-12-__ | | `abc1234` | Docker Compose dev, Chrome | Pass | | |
| TC-AUTH-04 | 2026-12-__ | | `abc1234` | Docker Compose dev, Chrome | Fail | KAN-___ | Ảnh chụp màn hình |

Quy ước: **Pass** khi kết quả thực tế đúng cột "Kết quả mong đợi"; **Fail** khi khác; **Blocked** khi không chạy được do lỗi khác hoặc thiếu môi trường (ghi lý do). Test case Fail phải có Bug; sau khi sửa phải chạy lại (regression) và ghi vòng kế tiếp.

## 5. Mẫu báo lỗi (Bug) trên Jira

Project `KAN`, loại issue **Bug**, label `role-tester-qa` và nhãn tuần (ví dụ `tuan-6`). Định dạng Description theo wiki markup của Jira (như `jira/backlog-jira-import.csv`).

**Summary:** `[Bug][<Module>] <Mô tả ngắn hiện tượng>` (ví dụ `[Bug][Phạt] Trả trễ 1 ngày tính sai số tiền phạt`).

**Description:**

```
h3. Môi trường
- Phiên bản: commit <hash> trên nhánh develop
- Môi trường: Docker Compose dev / demo trực tuyến; trình duyệt <Chrome ...>
- Tài khoản: <admin1 / thuthu1 / docgia1>
- Dữ liệu: <dữ liệu mẫu gốc / các bước chuẩn bị>

h3. Test case liên quan
- Mã TC: <TC-FINE-03>
- FR/UC: <FR-29, UC20>

h3. Các bước tái hiện
# <Bước 1>
# <Bước 2>
# <Bước 3>

h3. Kết quả mong đợi
<Theo cột "Kết quả mong đợi" của test case hoặc theo SRS/API contract>

h3. Kết quả thực tế
<Mô tả, mã HTTP, thông điệp lỗi, ảnh chụp, log; đính kèm tệp>

h3. Mức độ ảnh hưởng
<Blocker / Critical / Major / Minor> - <lý do>; tần suất: <luôn luôn / thỉnh thoảng>
```

**Trường khác:** Priority (Highest/High/Medium/Low theo mức độ trên), Assignee (Backend hoặc Frontend tùy lớp lỗi), Linked issues: `relates to` ticket tính năng; sau khi sửa chuyển về QA để chạy lại test case.

Ví dụ điền mẫu (**minh họa định dạng, không phải lỗi thật**):

```
Summary: [Bug][Phạt] Trả trễ 1 ngày tính sai số tiền phạt
h3. Môi trường
- Phiên bản: commit abc1234 trên develop; Docker Compose dev; Chrome
- Tài khoản: thuthu1
h3. Test case liên quan
- TC-FINE-03 (FR-29, UC20)
h3. Các bước tái hiện
# Lập phiếu mượn BC000001 cho DG000003
# Chỉnh due_date = hôm nay - 1
# POST /api/loans/return với condition GOOD
h3. Kết quả mong đợi
fines có 1 khoản OVERDUE amount 5000
h3. Kết quả thực tế
(điền khi gặp lỗi)
h3. Mức độ ảnh hưởng
Critical - sai tiền phạt
```

## 6. Phần chưa thực hiện

| Hạng mục | Lý do | Kế hoạch |
|---|---|---|
| Chạy `mvn verify` (unit và integration backend), số liệu pass/fail | Môi trường soạn tài liệu không có Docker daemon; chưa có kết quả CI trong tài liệu | Cập nhật bảng ở mục 2.1 từ CI khi job `backend` chạy |
| Coverage backend (JaCoCo) | Phụ thuộc kết quả `mvn verify` | Lấy từ CI |
| `npm run build` frontend | Chưa chạy trong phạm vi ticket | CI job `Frontend (ReactJS)` chạy |
| Newman (24 request) | Cần backend, Keycloak, PostgreSQL chạy thật | CI job `api-test` |
| 258 test case thủ công | Chưa tổ chức vòng chạy | Tuần 6, xem [01-test-plan.md](01-test-plan.md) mục 7 |
| Hiệu năng tra cứu 10.000 đầu sách (NFR-09) | Cần dữ liệu lớn | [TC-SEARCH-24](18-tc-tim-kiem.md) |
| Nhật ký lỗi (Bug) | Chưa có lỗi nào được ghi trong vòng này | Mục 5 |
