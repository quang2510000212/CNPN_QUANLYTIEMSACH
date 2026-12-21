# 04. Đặc tả yêu cầu phần mềm (SRS)

## Lịch sử phiên bản

| Phiên bản | Ngày | Nội dung | Ticket |
|---|---|---|---|
| 0.1 | 2026-12-13 | Bản nháp đầu: 41 FR, 34 NFR theo hệ thống đã cài đặt | KAN-60, KAN-61 |
| 1.0 | 2026-12-21 | **Bản cuối**: cập nhật giao diện responsive (menu Drawer, `PageState`, hook `useAsync`), đóng gói frontend (Dockerfile, nginx, `vercel.json`), CI Newman, integration test Testcontainers, số liệu kiểm thử thực tế | KAN-155 |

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
| FR-15 | Tra cứu sách theo từ khóa (tên, tác giả, ISBN; không phân biệt hoa thường, hỗ trợ không dấu), lọc theo thể loại, tác giả, NXB, năm, còn sẵn; phân trang và sắp xếp theo `title`, `publishYear`, `createdAt` (trường sắp xếp khác trả 400; `size` tối đa 100, lớn hơn thì cắt về 100) | US-07.1 | công khai |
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
| FR-38 | Xuất báo cáo PDF hoặc Excel: thống kê mượn trả theo kỳ, danh sách quá hạn hiện tại, tổng tiền phạt theo kỳ; kỳ báo cáo phải có `from`, `to`, `from` không sau `to`, tối đa 366 ngày; `format` chỉ nhận `pdf` hoặc `xlsx`; vi phạm trả 400 | US-08.2 | `REPORT_VIEW` |
| FR-39 | Export danh sách phiếu mượn ra Excel theo bộ lọc | US-07.3 | `REPORT_VIEW` |
| FR-40 | Thông báo trong ứng dụng (biểu tượng chuông): danh sách, đếm chưa đọc, đánh dấu đã đọc từng thông báo hoặc tất cả; loại DUE_SOON, OVERDUE, RESERVATION_READY, SYSTEM | US-08.3 | đăng nhập |
| FR-41 | Job 07:00 hằng ngày nhắc trả sách trước hạn 2 ngày (DUE_SOON) và ngày đầu quá hạn (OVERDUE): lưu thông báo và gửi email cho độc giả | US-08.3 | — (hệ thống) |

**Tổng số yêu cầu chức năng: 41 (FR-01 đến FR-41).**

## 4. Yêu cầu phi chức năng

### 4.1 Bảo mật

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NFR-01 | Xác thực bằng OIDC Authorization Code + PKCE (S256), client frontend `thuvien-frontend` là client công khai, không dùng implicit flow, không lưu mật khẩu ở ứng dụng | Realm `thu-vien`, `keycloak-js` |
| NFR-02 | Backend là OAuth2 Resource Server không giữ phiên (stateless), xác thực JWT bằng JWKS và kiểm tra `iss`; token truy cập sống ngắn (300 giây), phiên SSO nhàn rỗi tối đa 30 phút | `SecurityConfig`, cấu hình realm |
| NFR-03 | Phân quyền RBAC: vai trò trong Keycloak, quyền chi tiết trong PostgreSQL, kiểm tra ở API bằng `@PreAuthorize` (401/403 dạng JSON) và ở giao diện bằng route guard; đổi quyền không cần sửa mã hay khởi động lại | `KeycloakJwtConverter`, `PermissionService` (cache, xóa khi đổi ma trận) |
| NFR-04 | Chống dò mật khẩu: khóa tạm sau 5 lần nhập sai (chờ 60 giây, tăng dần đến tối đa 15 phút) | `bruteForceProtected` trong realm |
| NFR-05 | Nhật ký hoạt động: chỉ Admin có `AUDIT_VIEW` xem được; ghi người thực hiện, hành động, đối tượng, địa chỉ IP, thời điểm | `AuditAspect`, `KeycloakLoginEventJob` |
| NFR-06 | Chỉ cho phép CORS từ origin cấu hình (`CORS_ORIGINS`); không tin dữ liệu từ client: kiểm tra đầu vào ở backend, trả lỗi dạng thống nhất; giới hạn file upload (ảnh 2 MB, Excel 5 MB) | `SecurityConfig`, Bean Validation |
| NFR-07 | Bí mật (mật khẩu DB, client secret, SMTP) đặt qua biến môi trường; production phải xóa client `thuvien-api-test`, đổi mật khẩu tài khoản demo và dùng HTTPS | `docs/trien-khai.md` mục 4, 5 |
| NFR-08 | Độc giả chỉ truy cập dữ liệu của chính mình (`/api/me/**`); lượt mượn của người khác trả 404 | `MyLoanService` |

### 4.2 Hiệu năng

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NFR-09 | Tra cứu sách phản hồi dưới 1 giây với kho 10.000 đầu sách (từ khóa, bộ lọc, sắp xếp) | Chỉ mục trên `lower(title)`, thể loại, NXB, năm; tìm không dấu bằng `unaccent` (V5) |
| NFR-10 | Mọi API danh sách phân trang (`page`, `size`, `sort`), kích thước trang có giới hạn; không trả toàn bộ bảng lớn một lần | `PageResponse`, kiểm tra tham số |
| NFR-11 | Ánh xạ vai trò sang quyền được cache để không truy vấn DB ở mỗi request | `@Cacheable("rolePermissions")` |
| NFR-12 | Job lập lịch chạy nền, không chặn request: nhắc hạn 07:00, hết hạn đặt trước 00:05, kéo sự kiện Keycloak mỗi 5 phút | `@Scheduled` |

### 4.3 Khả dụng và giao diện

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NFR-13 | Giao diện tiếng Việt, thông báo lỗi tiếng Việt, rõ nguyên nhân (ví dụ "Đã gia hạn tối đa 1 lần") | Thông điệp lỗi trong service và `GlobalExceptionHandler` |
| NFR-14 | Giao diện responsive, hiển thị tốt ở 375 px và 1440 px; có trạng thái đang tải, rỗng, lỗi | Ant Design; dưới 992 px menu thu thành Drawer, dưới 576 px lớp phủ rộng 100%; component `PageState` thống nhất trạng thái đang tải, rỗng, lỗi; hook `useAsync` tải dữ liệu; ticket US-11.2 |
| NFR-15 | Menu và nút chỉ hiện khi người dùng có quyền; người không đủ quyền gặp trang 403 thân thiện | `RequirePermission` |
| NFR-16 | Thao tác quầy nhanh: nhập hoặc quét mã vạch liên tiếp ở màn hình mượn và trả | Màn hình `/muon-tra/muon`, `/muon-tra/tra` |
| NFR-17 | Tài liệu API tự sinh, truy cập được ở `/swagger-ui.html` | springdoc |

### 4.4 Tương thích

| Mã | Yêu cầu |
|---|---|
| NFR-18 | Chạy trên trình duyệt hiện đại (Chrome, Edge, Firefox, Safari bản mới) |
| NFR-19 | File Excel đúng chuẩn .xlsx mở được bằng Microsoft Excel và LibreOffice; PDF dùng phông Unicode hiển thị đúng tiếng Việt |
| NFR-20 | Máy chủ chạy được trên Linux có Docker (backend và frontend đều có Dockerfile); yêu cầu JDK 21, Node.js 20+ khi phát triển |

### 4.5 Độ tin cậy và toàn vẹn dữ liệu

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NFR-21 | Cấu trúc CSDL do Flyway quản lý (V1 đến V6), có ràng buộc khóa ngoại, duy nhất và kiểm tra giá trị | `db/migration` |
| NFR-22 | Thao tác nhiều bước (lập phiếu, trả sách, thu phạt) thực hiện trong một giao dịch; thu phạt khóa dòng để tránh thu hai lần | `@Transactional`, `findByIdForUpdate` |
| NFR-23 | Sao lưu được: volume `pgdata` và `uploads`; hướng dẫn `pg_dump` | `docs/trien-khai.md` |

### 4.6 Khả năng bảo trì và kiểm thử

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NFR-24 | Mã chia module rõ ràng theo lớp web, service, repository, entity | Xem [07-kien-truc.md](07-kien-truc.md) |
| NFR-25 | Unit test backend (JUnit 5, Mockito) với độ phủ JaCoCo tối thiểu 70% cho lớp service (mục tiêu của US-10.2) | `mvn verify`, báo cáo `target/site/jacoco` |
| NFR-26 | Integration test Spring Boot với Testcontainers (PostgreSQL) cho luồng chính; test truy cập trái phép bằng MockMvc `jwt()` | US-03.5, US-10.3 |
| NFR-27 | Unit test frontend bằng Vitest và React Testing Library; kiểm tra tĩnh bằng oxlint | `npm test`, `npm run lint`, `npm run test:coverage` (283 test, xem [kết quả kiểm thử](../testing/03-ket-qua-kiem-thu.md)) |
| NFR-28 | API test tự động bằng Postman/Newman chạy trong CI | `tests/postman` |
| NFR-29 | Tích hợp liên tục (GitHub Actions): mỗi lần đẩy mã chạy build và test backend, API test Newman, build và test frontend | `.github/workflows/ci.yml` |
| NFR-30 | Mỗi commit gắn mã ticket Jira `KAN-xx`; nhánh `feature/KAN-xx-...` hợp nhất vào `develop` bằng `--no-ff` | Quy trình `CLAUDE.md` |

### 4.7 Triển khai

| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NFR-31 | Chạy môi trường phát triển bằng một lệnh `docker compose -f infra/docker-compose.yml up -d` (PostgreSQL, Keycloak có import realm, Mailpit) | `infra/docker-compose.yml` |
| NFR-32 | Triển khai production bằng `infra/docker-compose.prod.yml` (PostgreSQL, Keycloak chế độ `start`, backend, frontend, reverse proxy HTTPS) hoặc nền tảng Render/Railway + Vercel/Netlify; cấu hình qua biến môi trường | `docs/trien-khai.md` mục 5, 6 |
| NFR-33 | Backend có endpoint sức khỏe `/actuator/health` công khai dùng cho health check | `SecurityConfig` |
| NFR-34 | Có tài khoản demo cho 3 vai trò ở môi trường dev để giảng viên chấm | `docs/trien-khai.md` mục 4 |

**Tổng số yêu cầu phi chức năng: 34 (NFR-01 đến NFR-34).**

## 5. Ràng buộc, truy vết và phụ lục

### 5.1 Truy vết user story sang yêu cầu

| User story | Yêu cầu chức năng |
|---|---|
| US-03.1 Đăng nhập | FR-01 |
| US-03.2 Đăng ký, quên mật khẩu | FR-02 |
| US-03.3 Vai trò, ma trận quyền | FR-06, FR-07 |
| US-03.4 Quản lý người dùng | FR-08, FR-09 |
| US-03.5 Kiểm tra quyền | FR-03, FR-04, FR-05 |
| US-03.6 Nhật ký | FR-10 |
| US-04.1 Đầu sách | FR-12, FR-13 |
| US-04.2 Danh mục | FR-11 |
| US-04.3 Bản sao | FR-14 |
| US-05.1 Độc giả, thẻ | FR-20, FR-21 |
| US-05.2 Trang cá nhân | FR-23, FR-32 |
| US-06.1 Lập phiếu mượn | FR-24, FR-25, FR-26, FR-27 |
| US-06.2 Trả sách, phạt | FR-28, FR-29 |
| US-06.3 Đặt trước | FR-30, FR-31 |
| US-06.4 Gia hạn | FR-33 |
| US-06.5 Thu phạt | FR-34, FR-35, FR-36 |
| US-07.1 Tra cứu | FR-15, FR-16 |
| US-07.2 Import | FR-18 |
| US-07.3 Export | FR-19, FR-22, FR-39 |
| US-08.1 Dashboard | FR-37 |
| US-08.2 Báo cáo | FR-38 |
| US-08.3 Nhắc hạn | FR-40, FR-41 |
| US-09.1 Gợi ý | FR-16, FR-17 |

### 5.2 Lưu ý về sai khác giữa hợp đồng và cài đặt

- Hợp đồng (`docs/api-contract.md`, mục 8) đã tách lịch job theo cài đặt từ KAN-134: nhắc hạn chạy 07:00 (`DueReminderJob`), hết hạn đặt trước chạy 00:05 (`ReservationExpiryService`). Không còn sai khác về lịch job.
- `unpaidFines` của độc giả là **số khoản** phạt chưa đóng, không phải số tiền; tổng tiền chưa thu nằm ở `unpaidFinesTotal` của dashboard.
