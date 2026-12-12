# 04. Đặc tả yêu cầu phần mềm (SRS)

Theo cấu trúc IEEE 830. Tickets KAN-60 (yêu cầu chức năng) và KAN-61 (yêu cầu phi chức năng), user story US-01.3.
Mã yêu cầu: **FR-xx** (chức năng), **NFR-xx** (phi chức năng). Cột "US" là mã user story trong `jira/backlog-jira-import.csv`; cột "Quyền" là mã quyền trong bảng `permissions` (xem [08-ma-tran-quyen.md](08-ma-tran-quyen.md)).

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu mô tả đầy đủ yêu cầu của **Website hỗ trợ hệ thống phân quyền vai trò trong thư viện** (LV23-038) làm căn cứ phát triển, kiểm thử và nghiệm thu. Đối tượng đọc: nhóm phát triển, giảng viên chấm, người kiểm thử.

### 1.2 Phạm vi

Hệ thống số hóa nghiệp vụ thư viện trường (tra cứu, quản lý sách và độc giả, mượn – trả – phạt, đặt trước, gia hạn, báo cáo, thông báo) với trọng tâm là **phân quyền động theo vai trò**: vai trò là realm role của Keycloak, quyền chi tiết lưu trong PostgreSQL, Admin chỉnh ma trận quyền ngay trên giao diện mà không sửa mã. Chi tiết trong/ngoài phạm vi xem [02-actor-pham-vi.md](02-actor-pham-vi.md).

### 1.3 Định nghĩa, từ viết tắt

| Thuật ngữ | Ý nghĩa |
|---|---|
| RBAC | Role-Based Access Control, phân quyền theo vai trò |
| OIDC | OpenID Connect, giao thức xác thực trên OAuth 2.0 |
| PKCE | Proof Key for Code Exchange, bảo vệ luồng Authorization Code cho client công khai |
| JWT | JSON Web Token, access token do Keycloak cấp |
| Đầu sách | Thông tin bibliographic của một tựa sách (ISBN, tên, tác giả...) |
| Bản sao | Một cuốn sách vật lý có mã vạch, trạng thái AVAILABLE, BORROWED, RESERVED, DAMAGED, LOST |
| Lượt mượn (LoanItem) | Một bản sao trong một phiếu mượn |
| Phiếu mượn (Loan) | Một lần mượn gồm một hoặc nhiều lượt mượn |
| SRS, UC, FR, NFR | Đặc tả yêu cầu phần mềm, use case, yêu cầu chức năng, yêu cầu phi chức năng |

### 1.4 Tài liệu tham chiếu

`docs/api-contract.md`, `docs/erd.md`, `docs/data-dictionary.md`, `docs/trien-khai.md`, `jira/backlog-jira-import.csv`, các tài liệu trong `docs/analysis/`.

### 1.5 Bố cục tài liệu

Mục 2 mô tả tổng quan; mục 3 các yêu cầu chức năng; mục 4 yêu cầu phi chức năng; mục 5 ràng buộc, giả định và truy vết.

## 2. Mô tả tổng quan

### 2.1 Bối cảnh sản phẩm

Hệ thống gồm bốn thành phần: ReactJS SPA (giao diện), Spring Boot REST API (nghiệp vụ), PostgreSQL (dữ liệu nghiệp vụ và ma trận quyền), Keycloak (định danh, vai trò). Email gửi qua SMTP. Xem [07-kien-truc.md](07-kien-truc.md).

### 2.2 Chức năng tổng quát

Năm module: (1) Xác thực và phân quyền; (2) Danh mục và sách; (3) Độc giả; (4) Mượn trả; (5) Báo cáo và thông báo. Sơ đồ xem [05-use-case.md](05-use-case.md).

### 2.3 Đặc điểm người dùng

| Actor | Đặc điểm |
|---|---|
| Khách | Chỉ tra cứu; không cần kỹ năng đặc biệt |
| Độc giả (`READER`) | Sinh viên, giảng viên; thao tác trên trình duyệt, điện thoại |
| Thủ thư (`LIBRARIAN`) | Làm việc thường xuyên ở quầy, cần thao tác nhanh bằng mã vạch |
| Admin (`ADMIN`) | Có hiểu biết về phân quyền, quản trị hệ thống |

### 2.4 Ràng buộc chung

- Backend Java 21, Spring Boot 3; frontend ReactJS (Vite); PostgreSQL 16; Keycloak 26; chạy bằng Docker Compose.
- API tuân theo `docs/api-contract.md`: JSON UTF-8, phân trang `page/size/sort`, lỗi dạng `{ timestamp, status, error, message, path, fieldErrors }`.
- Tiền tệ là số nguyên VND; thời điểm theo ISO-8601; job lập lịch dùng múi giờ Asia/Ho_Chi_Minh.

### 2.5 Giả định và phụ thuộc

- Keycloak và PostgreSQL hoạt động; SMTP sẵn sàng để gửi email nhắc hạn.
- Thu tiền phạt bằng tiền mặt tại quầy, hệ thống chỉ ghi nhận.
- Giá sách (`books.price`) có giá trị để tính phạt hư hỏng/mất.

## 3. Yêu cầu chức năng

Quy ước: quyền ghi `công khai` là không cần đăng nhập; `đăng nhập` là chỉ cần token hợp lệ.

### 3.1 Module Xác thực và phân quyền

| Mã | Yêu cầu | US | Quyền |
|---|---|---|---|
| FR-01 | Người dùng đăng nhập, đăng xuất qua Keycloak bằng Authorization Code + PKCE; frontend tự làm mới token, đăng xuất kết thúc cả phiên Keycloak | US-03.1 | đăng nhập |
| FR-02 | Khách tự đăng ký tài khoản và đặt lại mật khẩu qua email (chức năng Keycloak); tài khoản mới mặc định có vai trò `READER` | US-03.2 | công khai |
| FR-03 | `GET /api/me` trả thông tin người dùng, vai trò, danh sách quyền, `readerId`; lần đầu người có vai trò `READER` gọi thì tự tạo hồ sơ độc giả (mã thẻ `DG` + 6 số, loại STUDENT, hạn thẻ 1 năm). `GET /api/me/permissions` trả mảng mã quyền | US-03.5 | đăng nhập |
| FR-04 | Backend kiểm tra chữ ký JWT qua JWKS và issuer, ánh xạ vai trò trong token sang quyền ở bảng `role_permissions`; mọi endpoint nghiệp vụ có `@PreAuthorize("hasAuthority('...')")`; trả JSON 401 khi chưa đăng nhập, 403 khi thiếu quyền | US-03.5 | — |
| FR-05 | Frontend lấy quyền từ `/api/me/permissions`, chặn route (`RequirePermission`), ẩn menu và nút theo quyền; API trả 403 thì chuyển đến trang `/403` | US-03.5 | — |
| FR-06 | Admin xem, tạo, sửa mô tả, xóa vai trò (realm role Keycloak qua Admin API); tên vai trò khớp `^[A-Z][A-Z0-9_]{2,30}$`; tên trùng trả 409; không xóa được vai trò hệ thống ADMIN, LIBRARIAN, READER (400) | US-03.3 | `ROLE_MANAGE` (xem danh sách: `ROLE_MANAGE` hoặc `USER_MANAGE`) |
| FR-07 | Admin xem ma trận vai trò × quyền (hàng là quyền nhóm theo module, cột là vai trò) và cập nhật quyền của từng vai trò; không được bỏ `ROLE_MANAGE` khỏi ADMIN (400); mã quyền không tồn tại trả 400; thay đổi xóa cache và có hiệu lực ở lần gọi API kế tiếp | US-03.3 | `ROLE_MANAGE` |
| FR-08 | Admin tìm kiếm người dùng (từ khóa, vai trò, trạng thái, phân trang), tạo người dùng với mật khẩu tạm, sửa thông tin | US-03.4 | `USER_MANAGE` |
| FR-09 | Admin khóa/mở khóa tài khoản (không tự khóa chính mình, 400), gán/thu hồi vai trò, gửi email đặt lại mật khẩu | US-03.4 | `USER_MANAGE` |
| FR-10 | Hệ thống ghi nhật ký thao tác quan trọng (tạo/sửa/xóa, mượn, trả, gia hạn, đặt trước, thu phạt, đổi quyền, import, đặt lại mật khẩu) bằng AOP và nhập sự kiện đăng nhập, đăng nhập lỗi từ Keycloak; Admin lọc theo người dùng, hành động, khoảng thời gian | US-03.6 | `AUDIT_VIEW` |

### 3.2 Module Danh mục và sách

| Mã | Yêu cầu | US | Quyền |
|---|---|---|---|
| FR-11 | Xem danh sách thể loại, tác giả, nhà xuất bản (công khai); thêm, sửa, xóa từng danh mục; tên trùng trả 409; không xóa được mục đang có sách sử dụng (409) | US-04.2 | công khai (xem); `BOOK_MANAGE` (ghi) |
| FR-12 | Thủ thư thêm, sửa, xóa đầu sách (ISBN, tên, tác giả, thể loại, NXB, năm xuất bản, mô tả, giá); ISBN trùng trả 409; không xóa được sách còn bản sao đang mượn hoặc có lịch sử mượn/đặt trước (409) | US-04.1 | `BOOK_MANAGE` |
| FR-13 | Tải ảnh bìa (jpg/png, tối đa 2 MB) và phục vụ ảnh công khai qua `/api/files/covers/{filename}` | US-04.1 | `BOOK_MANAGE` (tải lên) |
| FR-14 | Quản lý bản sao: xem danh sách theo sách, thêm (mã vạch duy nhất, 409 nếu trùng), sửa kệ và trạng thái, xóa (409 nếu đang mượn hoặc có lịch sử); không đổi tay sang hoặc khỏi trạng thái BORROWED | US-04.3 | `BOOK_VIEW` (xem); `BOOK_MANAGE` (ghi) |
| FR-15 | Tra cứu sách theo từ khóa (tên, tác giả, ISBN; không phân biệt hoa thường, hỗ trợ không dấu), lọc theo thể loại, tác giả, NXB, năm, còn sẵn; phân trang và sắp xếp theo `title`, `publishYear`, `createdAt` | US-07.1 | công khai |
| FR-16 | Xem chi tiết sách (số bản sao, số bản sẵn sàng) và danh sách sách tương tự (cùng thể loại, tác giả) | US-07.1, US-09.1 | công khai |
| FR-17 | Gợi ý sách cho độc giả đã đăng nhập theo nội dung (thể loại, tác giả) kết hợp độ phổ biến, không gợi ý sách đã mượn; độc giả mới thấy sách mượn nhiều | US-09.1 | đăng nhập |
| FR-18 | Import sách từ file Excel (.xlsx, tối đa 5 MB): tải file mẫu, kiểm tra từng dòng, báo lỗi theo dòng; chế độ mặc định không ghi gì nếu có lỗi, chế độ `skipErrors=true` bỏ qua dòng lỗi | US-07.2 | `BOOK_IMPORT` |
| FR-19 | Export danh sách sách ra Excel theo bộ lọc hiện tại, tiêu đề cột tiếng Việt | US-07.3 | `BOOK_IMPORT` |

### 3.3 Module Độc giả

| Mã | Yêu cầu | US | Quyền |
|---|---|---|---|
| FR-20 | Thủ thư tìm kiếm độc giả (mã thẻ, tên, email; lọc loại và trạng thái), xem chi tiết (số sách đang mượn, số khoản phạt chưa đóng) | US-05.1 | `READER_VIEW` |
| FR-21 | Thêm, sửa độc giả (mã thẻ tự sinh; email không trùng, 409), gia hạn thẻ theo số tháng (1 đến 48), khóa/mở khóa thẻ | US-05.1 | `READER_MANAGE` |
| FR-22 | Export danh sách độc giả ra Excel theo bộ lọc | US-07.3 | `READER_VIEW` |
| FR-23 | Độc giả xem và cập nhật hồ sơ của chính mình (họ tên, điện thoại); chỉ thấy dữ liệu của mình | US-05.2 | đăng nhập |

### 3.4 Module Mượn trả

| Mã | Yêu cầu | US | Quyền |
|---|---|---|---|
| FR-24 | Mọi người dùng đăng nhập xem quy định mượn; Admin cập nhật (`loanDays`, `maxBooksStudent`, `maxBooksLecturer`, `finePerDay`, `damageFineRate`, `lostFineRate`, `holdDays`, `maxRenewals`); mặc định 14, 5, 10, 5000, 0,5, 1,0, 3, 1 | US-06.1 | đăng nhập (xem); `ROLE_MANAGE` (sửa) |
| FR-25 | Kiểm tra điều kiện mượn theo mã thẻ: trả về độc giả, `eligible` và danh sách lý do (thẻ khóa, thẻ hết hạn, đạt số sách tối đa, còn khoản phạt chưa đóng) | US-06.1 | `LOAN_CREATE` |
| FR-26 | Lập phiếu mượn bằng mã thẻ và mã vạch các bản sao: kiểm tra điều kiện, bản sao phải AVAILABLE (hoặc READY đúng người đặt), tổng số sách không vượt mức; hạn trả = ngày mượn + `loanDays`; bản sao chuyển BORROWED, đặt trước READY chuyển FULFILLED; lỗi trả 400 kèm lý do | US-06.1 | `LOAN_CREATE` |
| FR-27 | Xem danh sách phiếu mượn (lọc độc giả, trạng thái, quá hạn), chi tiết phiếu và danh sách đặt trước (lọc trạng thái) | US-06.1 | `LOAN_CREATE` |
| FR-28 | Tra cứu lượt mượn đang mở theo mã vạch: hiển thị phiếu, độc giả, số ngày trễ, phạt trễ hạn dự kiến | US-06.2 | `LOAN_RETURN` |
| FR-29 | Trả sách từng cuốn hoặc nhiều cuốn với tình trạng GOOD, DAMAGED hoặc LOST; tự tạo phạt trễ hạn (số ngày trễ × `finePerDay`), phạt hư hỏng (giá × `damageFineRate`), phạt mất (giá × `lostFineRate`); GOOD thì bản sao về AVAILABLE hoặc chuyển cho người đặt trước đầu hàng đợi, DAMAGED/LOST thì bản sao mang trạng thái tương ứng | US-06.2 | `LOAN_RETURN` |
| FR-30 | Độc giả đặt trước sách khi không còn bản sẵn sàng; không đặt trùng, không đặt sách đang mượn; xem và hủy đặt trước của mình (chỉ khi còn hiệu lực) | US-06.3 | `RESERVATION_OWN` |
| FR-31 | Hàng đợi đặt trước theo thứ tự thời gian: khi sách được trả, đặt trước đầu hàng đợi chuyển READY và giữ `holdDays` ngày; quá hạn giữ thì tự chuyển EXPIRED (job 00:05 hằng ngày) và nhả sách cho người kế tiếp | US-06.3 | — (hệ thống) |
| FR-32 | Độc giả xem sách đang mượn và lịch sử mượn (hạn trả, số ngày còn lại, quá hạn, số lần gia hạn) và danh sách khoản phạt của mình | US-05.2 | `LOAN_VIEW_OWN` |
| FR-33 | Độc giả gia hạn từng cuốn đang mượn: cộng thêm `loanDays` ngày; không được nếu đã trả, đã quá hạn, hết `maxRenewals` hoặc có người đặt trước (400 kèm lý do) | US-06.4 | `LOAN_RENEW_OWN` |
| FR-34 | Thủ thư xem danh sách khoản phạt, lọc theo trạng thái UNPAID/PAID và độc giả | US-06.5 | `FINE_MANAGE` |
| FR-35 | Ghi nhận thu tiền phạt (UNPAID thành PAID, lưu `paidAt`, `collectedBy`); khoản đã thu trả 409 | US-06.5 | `FINE_MANAGE` |
| FR-36 | In biên nhận PDF cho khoản phạt đã thu; chưa thu trả 400 | US-06.5 | `FINE_MANAGE` |

### 3.5 Module Báo cáo và thông báo

| Mã | Yêu cầu | US | Quyền |
|---|---|---|---|
| FR-37 | Dashboard: thẻ số liệu (tổng đầu sách, bản sao, đang mượn, quá hạn, độc giả hoạt động, tổng tiền phạt chưa thu), biểu đồ lượt mượn theo tháng, top sách mượn nhiều, tỷ trọng thể loại | US-08.1 | `REPORT_VIEW` |
| FR-38 | Xuất báo cáo PDF hoặc Excel: thống kê mượn trả theo kỳ, danh sách quá hạn hiện tại, tổng tiền phạt theo kỳ | US-08.2 | `REPORT_VIEW` |
| FR-39 | Export danh sách phiếu mượn ra Excel theo bộ lọc | US-07.3 | `REPORT_VIEW` |
| FR-40 | Thông báo trong ứng dụng (biểu tượng chuông): danh sách, đếm chưa đọc, đánh dấu đã đọc từng thông báo hoặc tất cả; loại DUE_SOON, OVERDUE, RESERVATION_READY, SYSTEM | US-08.3 | đăng nhập |
| FR-41 | Job 07:00 hằng ngày nhắc trả sách trước hạn 2 ngày (DUE_SOON) và ngày đầu quá hạn (OVERDUE): lưu thông báo và gửi email cho độc giả | US-08.3 | — (hệ thống) |

**Tổng số yêu cầu chức năng: 41 (FR-01 đến FR-41).**
