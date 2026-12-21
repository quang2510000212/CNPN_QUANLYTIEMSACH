# 02. Actor và phạm vi hệ thống

Ticket KAN-58, user story US-01.2. Nội dung bám theo hệ thống đã cài đặt (`docs/api-contract.md`, migration `V1__rbac_permissions.sql`, realm `thu-vien`).

## 1. Actor con người

Trong mô hình phân quyền, **vai trò (realm role) nằm ở Keycloak**, còn **quyền chi tiết nằm ở PostgreSQL** (xem [08-ma-tran-quyen.md](08-ma-tran-quyen.md)). Khách không phải vai trò mà là người chưa đăng nhập.

| Actor | Vai trò Keycloak | Mô tả | Mục tiêu chính |
|---|---|---|---|
| Khách | (không có, chưa đăng nhập) | Người truy cập website chưa có tài khoản hoặc chưa đăng nhập | Tra cứu sách, xem chi tiết sách, xem sách tương tự; đăng ký tài khoản (qua Keycloak) |
| Độc giả | `READER` | Sinh viên hoặc giảng viên có tài khoản. Vai trò `READER` là vai trò mặc định của tài khoản mới (`default-roles-thu-vien`). Hồ sơ độc giả (mã thẻ `DG` + 6 số) được tự tạo ở lần đầu gọi `/api/me` | Tra cứu, đặt trước sách, xem sách đang mượn, gia hạn, xem phạt và thông báo, nhận gợi ý sách, cập nhật hồ sơ |
| Thủ thư | `LIBRARIAN` | Nhân viên thư viện làm việc ở quầy | Quản lý đầu sách, bản sao, danh mục, độc giả; lập phiếu mượn, nhận trả sách, thu tiền phạt; import/export Excel; xem dashboard và báo cáo |
| Admin | `ADMIN` | Quản trị hệ thống, có toàn bộ 15 quyền | Quản lý người dùng, vai trò, ma trận quyền, quy định mượn; xem nhật ký hoạt động; làm được mọi việc của thủ thư |

Một người dùng có thể có nhiều vai trò; tập quyền là hợp của quyền các vai trò. Admin còn có thể tạo vai trò mới (ví dụ `LIBRARIAN_ASSISTANT`) và tích chọn quyền cho vai trò đó.

## 2. Actor hệ thống

| Actor | Mô tả | Tương tác với hệ thống |
|---|---|---|
| Keycloak | Máy chủ định danh (OIDC), realm `thu-vien` | Xác thực người dùng (Authorization Code + PKCE), cấp JWT, quản lý tài khoản và realm role, phát hiện đăng nhập sai nhiều lần (khóa tạm sau 5 lần), ghi sự kiện đăng nhập. Backend gọi Keycloak Admin REST API bằng client `thuvien-backend-admin` |
| Email/SMTP | Máy chủ gửi thư (Mailpit ở môi trường dev, SMTP thật ở production) | Nhận email nhắc hạn trả từ backend; Keycloak dùng để gửi thư đặt lại mật khẩu |
| Bộ lập lịch | Spring `@Scheduled` trong backend | `DueReminderJob` lúc 07:00 hằng ngày (nhắc trước hạn 2 ngày và ngày đầu quá hạn); `ReservationExpiryService` lúc 00:05 hằng ngày (hủy đặt trước READY quá `holdDays`); `KeycloakLoginEventJob` cứ 5 phút kéo sự kiện đăng nhập từ Keycloak vào nhật ký |

## 3. Phạm vi hệ thống

### 3.1 Trong phạm vi

| Nhóm | Chức năng |
|---|---|
| Xác thực và phân quyền | Đăng nhập/đăng xuất qua Keycloak (OIDC, PKCE), tự đăng ký, quên mật khẩu; ánh xạ vai trò sang quyền chi tiết; quản lý vai trò, ma trận quyền, người dùng; nhật ký hoạt động |
| Danh mục và sách | CRUD thể loại, tác giả, nhà xuất bản; CRUD đầu sách, ảnh bìa; quản lý bản sao (mã vạch, kệ, trạng thái); tra cứu công khai; sách tương tự và gợi ý; import/export Excel |
| Độc giả | Hồ sơ độc giả, thẻ (gia hạn, khóa), trang cá nhân |
| Mượn trả | Quy định mượn cấu hình được; lập phiếu mượn có kiểm tra điều kiện; trả sách và tính phạt; đặt trước có hàng đợi; gia hạn; quản lý, thu tiền phạt và biên nhận PDF |
| Báo cáo và thông báo | Dashboard; báo cáo PDF/Excel (mượn trả, quá hạn, tiền phạt); thông báo trong ứng dụng; nhắc hạn qua email |

### 3.2 Ngoài phạm vi

| Nội dung | Ghi chú |
|---|---|
| Thanh toán trực tuyến tiền phạt | Tiền phạt thu trực tiếp tại quầy, thủ thư ghi nhận "đã thu" |
| Sách điện tử, đọc/tải sách trực tuyến | Chỉ quản lý sách vật lý |
| Mượn liên thư viện, mua sắm, thanh lý sách | Không có trong yêu cầu |
| Ứng dụng di động riêng | Chỉ website, giao diện responsive |
| Máy quét mã vạch phần cứng, in nhãn | Mã vạch nhập tay hoặc dùng đầu đọc giả lập bàn phím |
| Đồng bộ với hệ thống đào tạo/sinh viên của trường | Hồ sơ độc giả tạo từ tài khoản hoặc do thủ thư nhập |
| Gợi ý sách bằng mô hình học máy | Chỉ gợi ý theo nội dung (thể loại, tác giả) kết hợp độ phổ biến |
| Đa ngôn ngữ giao diện ứng dụng | Giao diện tiếng Việt (Keycloak có vi/en) |

## 4. Sơ đồ ngữ cảnh

```mermaid
flowchart LR
    K["Khách"]
    DG["Độc giả"]
    TT["Thủ thư"]
    AD["Admin"]
    HT(("Hệ thống<br/>Thư viện RBAC"))
    KC["Keycloak"]
    SMTP["Email / SMTP"]
    SCH["Bộ lập lịch"]

    K -->|"tra cứu sách"| HT
    DG -->|"đặt trước, gia hạn, xem phạt"| HT
    TT -->|"mượn, trả, thu phạt, quản lý sách"| HT
    AD -->|"người dùng, vai trò, quy định, nhật ký"| HT
    HT <-->|"OIDC, Admin API"| KC
    HT -->|"email nhắc hạn"| SMTP
    SCH -->|"kích hoạt job"| HT
```
