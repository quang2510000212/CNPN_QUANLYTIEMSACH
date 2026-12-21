# 08. Ma trận vai trò × quyền

Ticket KAN-70, user story US-02.2 và US-03.3. Nguồn: `backend/src/main/resources/db/migration/V1__rbac_permissions.sql`, `docs/api-contract.md`, `frontend/src/routes/AppRoutes.jsx`.

## 1. Ma trận 15 quyền × 3 vai trò (dữ liệu khởi tạo)

Dấu ✓ là vai trò được gán quyền trong migration V1. Đây là **dữ liệu mặc định**; Admin có thể đổi ở màn hình `/quan-tri/vai-tro` (trừ quyền `ROLE_MANAGE` của ADMIN).

| Mã quyền | Module | ADMIN | LIBRARIAN | READER |
|---|---|:-:|:-:|:-:|
| `BOOK_VIEW` | Sách | ✓ | ✓ | ✓ |
| `BOOK_MANAGE` | Sách | ✓ | ✓ | |
| `BOOK_IMPORT` | Sách | ✓ | ✓ | |
| `READER_VIEW` | Độc giả | ✓ | ✓ | |
| `READER_MANAGE` | Độc giả | ✓ | ✓ | |
| `LOAN_CREATE` | Mượn trả | ✓ | ✓ | |
| `LOAN_RETURN` | Mượn trả | ✓ | ✓ | |
| `LOAN_VIEW_OWN` | Mượn trả | ✓ | | ✓ |
| `LOAN_RENEW_OWN` | Mượn trả | ✓ | | ✓ |
| `RESERVATION_OWN` | Mượn trả | ✓ | | ✓ |
| `FINE_MANAGE` | Phạt | ✓ | ✓ | |
| `REPORT_VIEW` | Báo cáo | ✓ | ✓ | |
| `USER_MANAGE` | Hệ thống | ✓ | | |
| `ROLE_MANAGE` | Hệ thống | ✓ | | |
| `AUDIT_VIEW` | Hệ thống | ✓ | | |
| **Tổng số quyền** | | **15** | **9** | **4** |

Nhận xét: LIBRARIAN có 9 quyền nghiệp vụ thư viện; READER có 4 quyền (xem sách và các thao tác của bản thân); ADMIN có toàn bộ 15. Vì ADMIN có `LOAN_VIEW_OWN`, `LOAN_RENEW_OWN`, `RESERVATION_OWN` nên Admin có hồ sơ độc giả (nếu có vai trò `READER`) vẫn dùng được chức năng của độc giả; LIBRARIAN không có ba quyền này. Khách (chưa đăng nhập) không có quyền nào, chỉ dùng được API công khai.

## 2. Mô tả quyền, endpoint và màn hình

Quyền "đăng nhập" nghĩa là chỉ cần token hợp lệ, không cần mã quyền.

| Quyền | Mô tả | Endpoint | Màn hình (route) |
|---|---|---|---|
| `BOOK_VIEW` | Xem danh mục sách, danh sách bản sao | `GET /api/books/{id}/copies` | `/sach` (xem) |
| `BOOK_MANAGE` | Thêm, sửa, xóa sách, thể loại, tác giả, NXB, bản sao; tải ảnh bìa | `POST/PUT/DELETE /api/books`, `/api/categories`, `/api/authors`, `/api/publishers`, `POST /api/books/{id}/cover`, `POST /api/books/{id}/copies`, `PUT/DELETE /api/copies/{id}` | `/sach` (sửa), `/danh-muc` |
| `BOOK_IMPORT` | Import và export sách bằng Excel | `GET /api/books/import/template`, `POST /api/books/import`, `GET /api/books/export` | `/sach` |
| `READER_VIEW` | Xem, tìm kiếm, export danh sách độc giả | `GET /api/readers`, `GET /api/readers/{id}`, `GET /api/readers/export` | `/doc-gia` |
| `READER_MANAGE` | Thêm, sửa, gia hạn thẻ, khóa độc giả | `POST /api/readers`, `PUT /api/readers/{id}`, `PUT .../extend`, `PUT .../lock` | `/doc-gia` |
| `LOAN_CREATE` | Kiểm tra điều kiện mượn, lập phiếu, xem phiếu và đặt trước | `GET /api/loans/check`, `POST /api/loans`, `GET /api/loans`, `GET /api/loans/{id}`, `GET /api/reservations` | `/muon-tra/muon`, `/muon-tra/phieu` |
| `LOAN_RETURN` | Ghi nhận trả sách | `GET /api/loan-items/by-barcode/{barcode}`, `POST /api/loans/return` | `/muon-tra/tra` |
| `LOAN_VIEW_OWN` | Xem sách đang mượn, lịch sử và khoản phạt của bản thân | `GET /api/me/loans`, `GET /api/me/fines` | `/ca-nhan` |
| `LOAN_RENEW_OWN` | Gia hạn sách của bản thân | `POST /api/me/loans/{loanItemId}/renew` | `/ca-nhan` |
| `RESERVATION_OWN` | Đặt trước, xem, hủy đặt trước của bản thân | `GET/POST /api/me/reservations`, `DELETE /api/me/reservations/{id}` | `/sach/:id` (nút đặt trước), `/ca-nhan` |
| `FINE_MANAGE` | Xem khoản phạt, ghi nhận thu tiền, in biên nhận | `GET /api/fines`, `POST /api/fines/{id}/pay`, `GET /api/fines/{id}/receipt` | `/phat` |
| `REPORT_VIEW` | Xem dashboard, xuất báo cáo, export phiếu mượn | `GET /api/dashboard/*`, `GET /api/reports/*`, `GET /api/loans/export` | `/bao-cao` |
| `USER_MANAGE` | Quản lý tài khoản (qua Keycloak Admin API); xem danh sách vai trò | `GET/POST /api/admin/users`, `PUT /api/admin/users/{id}`, `.../enabled`, `.../roles`, `POST .../reset-password`, `GET /api/admin/roles` | `/quan-tri/nguoi-dung` |
| `ROLE_MANAGE` | Quản lý vai trò, ma trận quyền, quy định mượn | `GET/POST /api/admin/roles`, `PUT/DELETE /api/admin/roles/{name}`, `GET /api/admin/permissions`, `GET/PUT /api/admin/role-permissions`, `PUT /api/loan-rules` | `/quan-tri/vai-tro` |
| `AUDIT_VIEW` | Xem nhật ký hoạt động | `GET /api/admin/audit-logs` | `/quan-tri/nhat-ky` |

Các endpoint **công khai** (không cần quyền): `GET /api/books`, `/api/books/{id}`, `/api/books/{id}/similar`, `/api/categories`, `/api/authors`, `/api/publishers`, `/api/files/covers/*`, `/api/public/**`, `/actuator/health`, Swagger. Các endpoint **chỉ cần đăng nhập**: `/api/me`, `/api/me/permissions`, `/api/me/profile`, `/api/me/recommendations`, `/api/notifications/**`, `GET /api/loan-rules`.

## 3. Trang frontend và quyền

Mỗi route có quyền được bọc bởi `RequirePermission` (`frontend/src/routes/AppRoutes.jsx`); thiếu quyền chuyển sang `/403`, đường dẫn không tồn tại vào `*` (trang 404). Menu bên trái ẩn mục không đủ quyền; dưới 992 px menu hiển thị dạng Drawer.

| Route | Quyền yêu cầu |
|---|---|
| `/`, `/tra-cuu`, `/sach/:id` | Công khai |
| `/ca-nhan` | Đăng nhập |
| `/sach` | `BOOK_VIEW` |
| `/danh-muc` | `BOOK_MANAGE` |
| `/doc-gia` | `READER_VIEW` |
| `/muon-tra/muon`, `/muon-tra/phieu` | `LOAN_CREATE` |
| `/muon-tra/tra` | `LOAN_RETURN` |
| `/phat` | `FINE_MANAGE` |
| `/bao-cao` | `REPORT_VIEW` |
| `/quan-tri/vai-tro` | `ROLE_MANAGE` |
| `/quan-tri/nguoi-dung` | `USER_MANAGE` |
| `/quan-tri/nhat-ky` | `AUDIT_VIEW` |

## 4. Nguyên tắc thiết kế

1. **Vai trò ở Keycloak, quyền ở PostgreSQL.** Vai trò (`ADMIN`, `LIBRARIAN`, `READER` và vai trò Admin tự tạo) là realm role trong token. Quyền chi tiết (15 mã) nằm ở bảng `permissions` và `role_permissions`. Keycloak lo định danh; ứng dụng lo nghiệp vụ phân quyền.
2. **Đổi quyền không cần sửa mã.** Admin tích chọn ma trận trên giao diện; `PermissionService` xóa cache và lần gọi API kế tiếp đọc quyền mới. Mã nguồn chỉ tham chiếu mã quyền (`@PreAuthorize("hasAuthority('LOAN_CREATE')")`), không tham chiếu tên vai trò cho nghiệp vụ.
3. **Kiểm tra ở hai tầng.** API chặn bằng `@PreAuthorize` (401 chưa đăng nhập, 403 thiếu quyền); giao diện ẩn menu, nút và chặn route để trải nghiệm tốt. Giao diện không phải biện pháp bảo mật duy nhất.
4. **Không bỏ `ROLE_MANAGE` của ADMIN.** Nếu không, không còn ai sửa được ma trận. API `PUT /api/admin/role-permissions/ADMIN` trả 400 `Không được bỏ quyền ROLE_MANAGE khỏi vai trò ADMIN`. Ba vai trò hệ thống không xóa được.
5. **Quyền nhỏ, tách đọc và ghi.** Tách `BOOK_VIEW` với `BOOK_MANAGE`, `READER_VIEW` với `READER_MANAGE` để cấp quyền xem mà không cho sửa; tách các quyền "của bản thân" (`*_OWN`) với quyền thao tác thay người khác.
6. **Tối thiểu đặc quyền.** Vai trò mới tạo chưa có quyền nào cho đến khi Admin gán; người dùng mới mặc định chỉ có `READER`.
7. **Truy vết.** Mọi thay đổi ma trận ghi nhật ký `PERMISSION_CHANGE`; đăng nhập và đăng nhập lỗi ghi từ sự kiện Keycloak.
8. **Dữ liệu cá nhân tách theo chủ sở hữu.** Các API `/api/me/**` luôn lấy định danh từ token, không nhận mã người dùng từ client, nên độc giả không xem hay sửa được dữ liệu của người khác.
