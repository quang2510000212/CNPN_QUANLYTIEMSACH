# 03. Tổng hợp test tự động và kết quả kiểm thử

Ticket **KAN-157**, user story US-10.1, US-10.2, US-10.4. Tài liệu ghi **số liệu thực tế đã đo** và đánh dấu rõ phần **chưa thực hiện**. Không có kết quả nào trong tài liệu này được suy đoán.

Ngày lập: 2026-12-13. Nhánh: `feature/KAN-139-KAN-157-tai-lieu-kiem-thu` (từ `develop`, commit `a42e34d`).

## 1. Tóm tắt trạng thái

| Hạng mục | Trạng thái | Số liệu |
|---|---|---|
| Test tự động backend (JUnit 5, Mockito, MockMvc) | **Đã viết, chưa chạy ở môi trường soạn tài liệu**; chờ kết quả CI | 57 lớp, 395 phương thức `@Test` (thêm 1 `@ParameterizedTest`) |
| Integration test backend (Testcontainers) | **Chưa chạy** (môi trường không có Docker daemon) | 1 lớp `ThuVienApplicationIT`, 7 phương thức |
| Coverage backend (JaCoCo) | **Chưa đo**; sẽ lấy từ CI (`GITHUB_STEP_SUMMARY` và artifact `jacoco-report`) | — |
| Test tự động frontend (Vitest) | **Đã chạy: đạt** | 18 file, 157 test, 157 pass, 0 fail |
| Lint frontend (oxlint) | Đã chạy: exit 0 (có cảnh báo, không có lỗi) | 30 dòng cảnh báo |
| Coverage frontend | **Chưa đo**: `package.json` chưa có script `test:coverage` và chưa cài `@vitest/coverage-v8` | — |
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

**Chưa chạy được ở môi trường soạn tài liệu** (không có Docker daemon nên không chạy được `ThuVienApplicationIT`; chưa chạy `mvn verify`). Số test pass/fail của backend vì vậy **chưa có**. Cách lấy số liệu thật:

1. Mở GitHub Actions, workflow `CI`, job `Backend (Spring Boot)`; bước `Build, unit test, integration test, coverage` chạy `mvn -B verify`.
2. Số test: mục `Tests run: N, Failures: F, Errors: E, Skipped: S` cuối log; báo cáo ở `backend/target/surefire-reports` và `failsafe-reports`.
3. Coverage: bảng "Coverage JaCoCo (backend)" ở phần tóm tắt job và artifact `jacoco-report`; đối chiếu mục tiêu NFR-25 (lớp service từ 70%).

Bảng cập nhật khi có kết quả CI (để trống đến khi có số liệu thật):

| Ngày | Commit | Lần chạy CI | Tests run | Failures | Errors | Skipped | Line coverage | Ghi chú |
|---|---|---|---:|---:|---:|---:|---:|---|
| | | | | | | | | |

## 3. Test tự động frontend

### 3.1 Số lượng (đếm từ mã nguồn)

| Tệp test | Số test |
|---|---:|
| `src/App.test.jsx` | 3 |
| `src/api/client.test.js` | 5 |
| `src/auth/auth.test.jsx` | 10 |
| `src/layout/notifications.test.jsx` | 5 |
| `src/pages/admin/audit/audit.test.jsx` | 7 |
| `src/pages/admin/roles/roles.test.jsx` | 10 |
| `src/pages/admin/users/users.test.jsx` | 8 |
| `src/pages/books/books.test.jsx` | 20 |
| `src/pages/catalog/catalog.test.jsx` | 8 |
| `src/pages/fines/fines.test.jsx` | 8 |
| `src/pages/loans/loans.test.jsx` | 15 |
| `src/pages/profile/profile.test.jsx` | 17 |
| `src/pages/public/public.test.jsx` | 16 |
| `src/pages/readers/readers.test.jsx` | 10 |
| `src/pages/reports/export.test.jsx` | 6 |
| `src/pages/reports/reports.test.jsx` | 4 |
| `src/utils/download.test.js` | 3 |
| `src/utils/format.test.js` | 2 |
| **Tổng** | **157** (18 tệp) |

### 3.2 Kết quả chạy thật

Lệnh: `cd frontend && npm ci && npx vitest --run` (Vitest 5.1.2, Node 22) trên nhánh này, ngày 2026-12-13.

| Lần chạy | Kết quả | Thời gian | Ghi chú |
|---|---|---|---|
| Lần 1 | Test Files **18 passed (18)**; Tests **157 passed (157)**; có **1 lỗi chưa được bắt** (`ReferenceError: window is not defined`, phát sinh từ `src/pages/catalog/catalog.test.jsx`, vị trí `react-dom-client.development.js` qua bộ lập lịch của React) | 150,58 giây | Máy đang chạy đồng thời tiến trình khác nên tải CPU cao. Vitest báo "Errors 1 error": mã thoát khác 0 theo mặc định của Vitest khi có lỗi chưa bắt (chưa ghi lại mã thoát lần này) |
| Lần 2 | Test Files **18 passed (18)**; Tests **157 passed (157)**; **không có lỗi**; mã thoát `0` | 143,24 giây | Cùng mã nguồn, cùng lệnh |

Nhận xét: 157/157 test đạt ở cả hai lần. Lỗi `window is not defined` ở lần 1 là lỗi **không ổn định** (không tái hiện ở lần 2), có dấu hiệu là một tác vụ bất đồng bộ của React chạy sau khi môi trường jsdom của tệp `catalog.test.jsx` đã bị hủy. Rủi ro: nếu xảy ra trên CI, job `Frontend` sẽ đỏ dù mọi test đạt. Đề xuất cho Frontend: kiểm tra dọn dẹp (`cleanup`, hủy bộ đếm thời gian, `await` thao tác bất đồng bộ cuối test) trong `catalog.test.jsx`. Ghi nhận thành lỗi theo mẫu ở mục 5 nếu tái hiện trên CI.

Lint: `npx oxlint` thoát với mã `0`, có 30 dòng cảnh báo (chủ yếu `react(set-state-in-effect)` và `react(only-export-components)`), không có lỗi.

Chưa thực hiện: `npm run build` (Vite build), đo coverage (xem 3.3).

### 3.3 Coverage frontend

`frontend/package.json` hiện chỉ có các script `dev`, `build`, `lint`, `preview`, `test`; **không có `test:coverage`** và chưa cài `@vitest/coverage-v8`. Vì vậy **không có số liệu coverage frontend**. Đề xuất (ngoài phạm vi ticket này, giao Frontend): thêm devDependency `@vitest/coverage-v8` và script `"test:coverage": "vitest --run --coverage"`, rồi đưa số liệu vào bảng dưới đây.

| Ngày | Statements | Branches | Functions | Lines |
|---|---:|---:|---:|---:|
| (chưa đo) | | | | |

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
| Coverage frontend | Chưa có script và thư viện coverage | Đề xuất ở mục 3.3 |
| `npm run build` frontend | Chưa chạy trong phạm vi ticket | CI job `Frontend (ReactJS)` chạy |
| Newman (24 request) | Cần backend, Keycloak, PostgreSQL chạy thật | CI job `api-test` |
| 258 test case thủ công | Chưa tổ chức vòng chạy | Tuần 6, xem [01-test-plan.md](01-test-plan.md) mục 7 |
| Hiệu năng tra cứu 10.000 đầu sách (NFR-09) | Cần dữ liệu lớn | [TC-SEARCH-24](18-tc-tim-kiem.md) |
| Nhật ký lỗi (Bug) | Chưa có lỗi nào được ghi trong vòng này | Mục 5 |
