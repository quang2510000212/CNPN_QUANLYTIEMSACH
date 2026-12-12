# 06. Đặc tả các use case chính

Ticket KAN-63, user story US-01.3. Mã UC dùng chung với [05-use-case.md](05-use-case.md). Thông báo lỗi và mã HTTP lấy đúng từ `docs/api-contract.md` và mã nguồn backend. Lỗi dạng thống nhất: `{ timestamp, status, error, message, path, fieldErrors }`.

Lỗi chung cho mọi use case cần đăng nhập: **401** `Chưa đăng nhập hoặc token không hợp lệ`; **403** `Bạn không có quyền thực hiện thao tác này`; **400** kèm `fieldErrors` khi dữ liệu gửi lên sai định dạng.

| Mã | Tên | Actor chính | Quyền |
|---|---|---|---|
| UC01 | Đăng nhập, đăng xuất | Khách (thành người dùng), Keycloak | Không (đăng nhập), mọi người dùng hợp lệ |
| UC04-05 | Quản lý vai trò và ma trận quyền | Admin, Keycloak | `ROLE_MANAGE` |
| UC07 | Quản lý người dùng | Admin, Keycloak | `USER_MANAGE` |
| UC09 | Tra cứu sách | Khách, Độc giả, Thủ thư | Công khai (không cần quyền) |
| UC13 | Quản lý đầu sách | Thủ thư | `BOOK_MANAGE` |
| UC15 | Import sách từ Excel | Thủ thư | `BOOK_IMPORT` |
| UC19 | Lập phiếu mượn | Thủ thư | `LOAN_CREATE` |
| UC20 | Trả sách và tính phạt | Thủ thư | `LOAN_RETURN` |
| UC21 | Đặt trước sách | Độc giả | `RESERVATION_OWN` |
| UC22 | Gia hạn sách | Độc giả | `LOAN_RENEW_OWN` |
| UC24 | Thu tiền phạt | Thủ thư, Độc giả | `FINE_MANAGE` |
| UC26 | Xuất báo cáo | Thủ thư, Admin | `REPORT_VIEW` |

Tổng cộng **12 use case** được đặc tả.

## 1. UC01 – Đăng nhập, đăng xuất

| Mục | Nội dung |
|---|---|
| Mã | UC01 |
| Tên | Đăng nhập, đăng xuất |
| Actor | Khách (thành người dùng), Keycloak |
| Mô tả | Người dùng xác thực qua Keycloak bằng OIDC Authorization Code + PKCE để dùng chức năng theo vai trò. |
| Quyền cần có | Không (đăng nhập), mọi người dùng hợp lệ |
| API | `GET /api/me`, `GET /api/me/permissions` |
| Tiền điều kiện | Có tài khoản Keycloak còn hoạt động (đã đăng ký ở UC02 hoặc do Admin tạo). |
| Hậu điều kiện | Frontend giữ token; người dùng thấy menu đúng vai trò; sự kiện LOGIN được kéo vào nhật ký (chu kỳ 5 phút). |

**Luồng chính**

1. Người dùng mở website và chọn Đăng nhập.
2. Frontend chuyển sang trang đăng nhập của Keycloak kèm `code_challenge` (PKCE S256).
3. Người dùng nhập tên đăng nhập và mật khẩu; Keycloak xác thực.
4. Keycloak chuyển về frontend kèm `code`; frontend đổi `code` lấy access token và refresh token.
5. Frontend gọi `GET /api/me` và `GET /api/me/permissions`; backend kiểm tra JWT, trả vai trò, quyền, `readerId` (tự tạo hồ sơ độc giả nếu là `READER` lần đầu).
6. Frontend hiển thị menu theo quyền. Khi chọn Đăng xuất, frontend kết thúc cả phiên Keycloak.

**Luồng thay thế và ngoại lệ**

- Sai mật khẩu: Keycloak báo lỗi; sau 5 lần sai tài khoản bị khóa tạm (chờ 60 giây, tăng dần đến 15 phút); sự kiện LOGIN_ERROR được ghi vào nhật ký.
- Tài khoản bị Admin khóa (`enabled=false`): Keycloak không cho đăng nhập.
- Token hết hạn: frontend tự refresh; nếu refresh thất bại, đưa về trang đăng nhập.
- Gọi API không kèm token hoặc token sai: 401 `Chưa đăng nhập hoặc token không hợp lệ`.

## 2. UC04-05 – Quản lý vai trò và ma trận quyền

| Mục | Nội dung |
|---|---|
| Mã | UC04-05 |
| Tên | Quản lý vai trò và ma trận quyền |
| Actor | Admin, Keycloak |
| Mô tả | Admin tạo, sửa, xóa vai trò (realm role Keycloak) và tích chọn quyền cho từng vai trò trên ma trận; thay đổi có hiệu lực mà không sửa mã. |
| Quyền cần có | `ROLE_MANAGE` |
| API | `GET/POST /api/admin/roles`, `PUT/DELETE /api/admin/roles/{name}`, `GET /api/admin/permissions`, `GET /api/admin/role-permissions`, `PUT /api/admin/role-permissions/{roleName}` |
| Tiền điều kiện | Đã đăng nhập với quyền `ROLE_MANAGE`; đang ở màn hình `/quan-tri/vai-tro`. |
| Hậu điều kiện | Ma trận quyền cập nhật trong PostgreSQL, cache bị xóa, nhật ký ghi lại; khi xóa vai trò, các dòng `role_permissions` của vai trò bị xóa. |

**Luồng chính**

1. Admin mở màn hình vai trò; hệ thống gọi `GET /api/admin/role-permissions` và hiển thị ma trận (hàng là quyền nhóm theo module, cột là vai trò).
2. Admin chọn Thêm vai trò, nhập tên (ví dụ `LIBRARIAN_ASSISTANT`) và mô tả; hệ thống gọi `POST /api/admin/roles`, Keycloak tạo realm role.
3. Admin tích hoặc bỏ tích các ô quyền của vai trò, bấm Lưu; hệ thống gọi `PUT /api/admin/role-permissions/{roleName}`.
4. Backend kiểm tra mã quyền hợp lệ, cập nhật bảng `role_permissions`, xóa cache quyền, ghi nhật ký `PERMISSION_CHANGE`.
5. Từ lần gọi API kế tiếp, người dùng thuộc vai trò đó nhận quyền mới.

**Luồng thay thế và ngoại lệ**

- Tên vai trò sai định dạng (không khớp `^[A-Z][A-Z0-9_]{2,30}$`): 400 `Tên vai trò chỉ gồm chữ in hoa, số, dấu gạch dưới; bắt đầu bằng chữ, dài 3-31 ký tự`.
- Tên vai trò trùng: 409.
- Xóa vai trò hệ thống ADMIN, LIBRARIAN, READER: 400 `Không thể xóa vai trò hệ thống {tên}`.
- Bỏ `ROLE_MANAGE` khỏi ADMIN: 400 `Không được bỏ quyền ROLE_MANAGE khỏi vai trò ADMIN`.
- Mã quyền không tồn tại: 400 `Mã quyền không tồn tại: ...`.
- Vai trò không tìm thấy: 404 `Không tìm thấy vai trò {tên}`.
- Thiếu quyền: 403 `Bạn không có quyền thực hiện thao tác này`.
- Keycloak không phản hồi: lỗi 5xx thông báo không gọi được Keycloak Admin API.

## 3. UC07 – Quản lý người dùng

| Mục | Nội dung |
|---|---|
| Mã | UC07 |
| Tên | Quản lý người dùng |
| Actor | Admin, Keycloak |
| Mô tả | Admin tạo tài khoản, sửa thông tin, khóa hoặc mở khóa, gán vai trò, gửi email đặt lại mật khẩu thông qua Keycloak Admin API. |
| Quyền cần có | `USER_MANAGE` |
| API | `GET/POST /api/admin/users`, `PUT /api/admin/users/{id}`, `PUT /api/admin/users/{id}/enabled`, `PUT /api/admin/users/{id}/roles`, `POST /api/admin/users/{id}/reset-password` |
| Tiền điều kiện | Đã đăng nhập với quyền `USER_MANAGE`; màn hình `/quan-tri/nguoi-dung`. |
| Hậu điều kiện | Tài khoản và vai trò được cập nhật ở Keycloak; nhật ký ghi CREATE/UPDATE/RESET_PASSWORD. |

**Luồng chính**

1. Admin tìm người dùng theo từ khóa, vai trò, trạng thái (`GET /api/admin/users`).
2. Admin chọn Thêm người dùng, nhập tên đăng nhập, email, họ tên, mật khẩu tạm (tối thiểu 8 ký tự) và vai trò; hệ thống gọi `POST /api/admin/users`.
3. Admin có thể sửa thông tin (`PUT /api/admin/users/{id}`), đổi vai trò (`PUT .../roles`), khóa/mở khóa (`PUT .../enabled`), gửi email đặt lại mật khẩu (`POST .../reset-password`, 204).
4. Mỗi thao tác ghi nhật ký; người dùng mới phải đổi mật khẩu khi đăng nhập lần đầu.

**Luồng thay thế và ngoại lệ**

- Tên đăng nhập hoặc email đã tồn tại trên Keycloak: 409 `Dữ liệu đã tồn tại trên Keycloak`.
- Tự khóa chính mình: 400 `Không thể tự khóa tài khoản của chính mình`.
- Mật khẩu ngắn hoặc để trống: 400 kèm `fieldErrors` (`Mật khẩu tối thiểu 8 ký tự`).
- Không tìm thấy người dùng: 404.
- Thiếu quyền: 403.

## 4. UC09 – Tra cứu sách

| Mục | Nội dung |
|---|---|
| Mã | UC09 |
| Tên | Tra cứu sách |
| Actor | Khách, Độc giả, Thủ thư |
| Mô tả | Tìm sách theo từ khóa và bộ lọc, xem sách còn bản sẵn sàng hay không, xem chi tiết và sách tương tự. |
| Quyền cần có | Công khai (không cần quyền) |
| API | `GET /api/books`, `GET /api/books/{id}`, `GET /api/books/{id}/similar` |
| Tiền điều kiện | Không cần đăng nhập. Màn hình `/tra-cuu`, `/sach/:id`. |
| Hậu điều kiện | Không thay đổi dữ liệu. |

**Luồng chính**

1. Người dùng nhập từ khóa (tên, tác giả hoặc ISBN; có thể không dấu).
2. Có thể lọc theo thể loại, tác giả, NXB, khoảng năm xuất bản, chỉ sách còn sẵn (`available=true`) và chọn sắp xếp.
3. Hệ thống gọi `GET /api/books?...` và trả danh sách phân trang gồm tên, tác giả, thể loại, NXB, năm, ảnh bìa, tổng bản sao, số bản sẵn sàng.
4. Người dùng chọn một sách để xem chi tiết (`GET /api/books/{id}`) và sách tương tự (`GET /api/books/{id}/similar`).
5. Nếu sách hết bản sẵn sàng và đã đăng nhập, người dùng có nút Đặt trước (UC21).

**Luồng thay thế và ngoại lệ**

- Không có kết quả: hiển thị trạng thái rỗng.
- Tham số phân trang sai: 400 `Số trang phải từ 0 trở lên` hoặc `Kích thước trang phải từ 1 trở lên`.
- Sắp xếp theo trường không hỗ trợ: 400 `Chỉ được sắp xếp theo: title, publishYear, createdAt`; chiều sai: 400 `Chiều sắp xếp phải là asc hoặc desc`.
- Sách không tồn tại: 404 `Không tìm thấy sách`.

## 5. UC13 – Quản lý đầu sách

| Mục | Nội dung |
|---|---|
| Mã | UC13 |
| Tên | Quản lý đầu sách |
| Actor | Thủ thư |
| Mô tả | Thủ thư thêm, sửa, xóa đầu sách, tải ảnh bìa; sách thuộc thể loại, tác giả, nhà xuất bản đã có. |
| Quyền cần có | `BOOK_MANAGE` |
| API | `POST/PUT/DELETE /api/books`, `POST /api/books/{id}/cover` |
| Tiền điều kiện | Đăng nhập với quyền `BOOK_MANAGE` (xem danh sách: `BOOK_VIEW`); màn hình `/sach`. |
| Hậu điều kiện | Đầu sách được lưu hoặc cập nhật, nhật ký ghi lại. |

**Luồng chính**

1. Thủ thư chọn Thêm sách và nhập ISBN, tên, tác giả (một hoặc nhiều), thể loại, NXB, năm xuất bản, giá, mô tả.
2. Hệ thống kiểm tra dữ liệu và ISBN chưa tồn tại, lưu sách (`POST /api/books`), trả BookDetail.
3. Thủ thư tải ảnh bìa (`POST /api/books/{id}/cover`, jpg hoặc png, tối đa 2 MB).
4. Thủ thư sửa (`PUT /api/books/{id}`) hoặc xóa (`DELETE /api/books/{id}`) khi cần; nhật ký ghi CREATE, UPDATE, DELETE.

**Luồng thay thế và ngoại lệ**

- ISBN trùng: 409 `ISBN {isbn} đã tồn tại`.
- Thể loại hoặc NXB không tồn tại: 400 `Thể loại không tồn tại` hoặc `Nhà xuất bản không tồn tại`; tác giả: 400 `Có tác giả không tồn tại`.
- Xóa sách còn bản sao đang mượn: 409 `Không thể xóa sách "{tên}" vì còn bản sao đang được mượn`; có lịch sử mượn hoặc đặt trước cũng 409.
- Ảnh quá 2 MB: 400 `Ảnh bìa tối đa 2MB`; sai định dạng: 400 `Ảnh bìa chỉ chấp nhận định dạng JPG hoặc PNG`; chưa chọn file: 400 `Chưa chọn file ảnh bìa`.
- Thiếu quyền: 403.

## 6. UC15 – Import sách từ Excel

| Mục | Nội dung |
|---|---|
| Mã | UC15 |
| Tên | Import sách từ Excel |
| Actor | Thủ thư |
| Mô tả | Nhập hàng loạt sách từ file Excel theo mẫu, có kiểm tra từng dòng. |
| Quyền cần có | `BOOK_IMPORT` |
| API | `GET /api/books/import/template`, `POST /api/books/import` |
| Tiền điều kiện | Đăng nhập với quyền `BOOK_IMPORT`; có file .xlsx đúng mẫu. |
| Hậu điều kiện | Các đầu sách hợp lệ được lưu cùng số bản sao tương ứng. |

**Luồng chính**

1. Thủ thư tải file mẫu (`GET /api/books/import/template`; cột ISBN, Tên sách, Tác giả (phân cách `;`), Thể loại, NXB, Năm XB, Giá, Mô tả, Số bản).
2. Thủ thư điền dữ liệu, chọn file và (tùy chọn) bật Bỏ qua dòng lỗi.
3. Hệ thống gọi `POST /api/books/import?skipErrors=...`, kiểm tra từng dòng.
4. Hệ thống trả `{ imported, skipped, errors: [{ row, message }] }`; nhật ký ghi IMPORT.

**Luồng thay thế và ngoại lệ**

- Không có `skipErrors` mà có dòng lỗi: không ghi dòng nào, trả danh sách lỗi theo dòng.
- `skipErrors=true`: bỏ qua dòng lỗi, ghi các dòng hợp lệ.
- Chưa chọn file: 400 `Chưa chọn file Excel`; quá 5 MB: 400 `File Excel tối đa 5MB`; không phải .xlsx: 400 `Chỉ chấp nhận file Excel định dạng .xlsx`.
- Sai mẫu: 400 `Sai mẫu file: cột đầu tiên phải là ISBN, hãy tải file mẫu`; file hỏng: 400 `Không đọc được file Excel, hãy kiểm tra file là .xlsx hợp lệ`.
- Thiếu quyền: 403.

## 7. UC19 – Lập phiếu mượn

| Mục | Nội dung |
|---|---|
| Mã | UC19 |
| Tên | Lập phiếu mượn |
| Actor | Thủ thư |
| Mô tả | Thủ thư lập phiếu mượn cho độc giả sau khi hệ thống kiểm tra điều kiện. |
| Quyền cần có | `LOAN_CREATE` |
| API | `GET /api/loans/check`, `POST /api/loans` |
| Tiền điều kiện | Đăng nhập với quyền `LOAN_CREATE`; màn hình `/muon-tra/muon`; độc giả có thẻ; bản sao có mã vạch. |
| Hậu điều kiện | Phiếu mượn được lưu; bản sao BORROWED; nhật ký BORROW. |

**Luồng chính**

1. Thủ thư nhập mã thẻ; hệ thống gọi `GET /api/loans/check?cardNumber=` và hiển thị thông tin độc giả, số sách đang mượn, mức tối đa, số khoản phạt chưa đóng.
2. Nếu đủ điều kiện (`eligible=true`), thủ thư nhập hoặc quét mã vạch từng bản sao.
3. Thủ thư xác nhận; hệ thống gọi `POST /api/loans` với `{ readerId, barcodes[] }`.
4. Hệ thống tạo phiếu và các lượt mượn với hạn trả = ngày mượn + `loanDays` (mặc định 14), chuyển bản sao sang BORROWED, chuyển đặt trước READY của độc giả sang FULFILLED, ghi nhật ký BORROW.
5. Hệ thống trả 201 và phiếu mượn.

**Luồng thay thế và ngoại lệ**

- Mã thẻ không tồn tại: 404 `Không tìm thấy độc giả với mã thẻ này`.
- Không đủ điều kiện: 400 `Độc giả không đủ điều kiện mượn: ...` với lý do `Thẻ thư viện đang bị khóa`, `Thẻ thư viện đã hết hạn ngày ...`, `Đã đạt số sách mượn tối đa (x/y)`, `Còn n khoản phạt chưa đóng`.
- Mượn thêm vượt mức: 400 `Vượt số sách được mượn: đang mượn x, mượn thêm y ...`.
- Mã vạch không tồn tại: 400 `Không tìm thấy bản sao với mã vạch: ...`.
- Bản sao không sẵn sàng (đang mượn, hư hỏng, mất, hoặc READY của người khác): 400 `Bản sao {mã} {lý do}, không thể cho mượn`.
- Danh sách mã vạch rỗng: 400 `Phiếu mượn phải có ít nhất một bản sao`; mã trống hoặc trùng: 400 `Mã vạch không được để trống` / `Mã vạch {mã} bị trùng trong phiếu mượn`.
- Thiếu quyền: 403.

## 8. UC20 – Trả sách và tính phạt

| Mục | Nội dung |
|---|---|
| Mã | UC20 |
| Tên | Trả sách và tính phạt |
| Actor | Thủ thư |
| Mô tả | Ghi nhận trả sách theo mã vạch, tự tính phạt trễ, hư hỏng, mất và xử lý hàng đợi đặt trước. |
| Quyền cần có | `LOAN_RETURN` |
| API | `GET /api/loan-items/by-barcode/{barcode}`, `POST /api/loans/return` |
| Tiền điều kiện | Đăng nhập với quyền `LOAN_RETURN`; màn hình `/muon-tra/tra`; bản sao đang được mượn. |
| Hậu điều kiện | Lượt mượn có `returnedAt` và tình trạng; khoản phạt (UNPAID) được tạo nếu có; trạng thái bản sao và đặt trước cập nhật. |

**Luồng chính**

1. Thủ thư quét mã vạch; hệ thống gọi `GET /api/loan-items/by-barcode/{barcode}` và hiển thị phiếu, độc giả, số ngày trễ, phạt trễ dự kiến.
2. Thủ thư chọn tình trạng từng cuốn: GOOD, DAMAGED hoặc LOST rồi xác nhận (`POST /api/loans/return`).
3. Hệ thống ghi `returnedAt`, tính phạt: trễ = số ngày trễ × `finePerDay`; hư hỏng = giá × `damageFineRate`; mất = giá × `lostFineRate`.
4. Nếu GOOD: bản sao về AVAILABLE, hoặc nếu có người đặt trước WAITING thì chuyển RESERVED, đặt trước đầu hàng đợi chuyển READY (giữ `holdDays` ngày) và gửi thông báo RESERVATION_READY. DAMAGED/LOST: bản sao mang trạng thái tương ứng.
5. Hệ thống trả `{ returned, fines }`, ghi nhật ký RETURN.

**Luồng thay thế và ngoại lệ**

- Không có lượt mượn mở cho mã vạch: 404 `Không có lượt mượn đang mở cho mã vạch {mã}`.
- Danh sách trả rỗng: 400 `Cần ít nhất một cuốn sách để trả`; lượt mượn trùng trong yêu cầu: 400 `Lượt mượn {id} bị trùng trong yêu cầu trả`.
- Sách đã trả trước đó: 400 `Sách {mã} đã được trả trước đó`.
- Lượt mượn không tồn tại: 404 `Không tìm thấy lượt mượn {id}`.
- Thiếu quyền: 403.

## 9. UC21 – Đặt trước sách

| Mục | Nội dung |
|---|---|
| Mã | UC21 |
| Tên | Đặt trước sách |
| Actor | Độc giả |
| Mô tả | Độc giả đặt trước sách đã hết bản sẵn sàng để được ưu tiên khi sách được trả; có thể hủy. |
| Quyền cần có | `RESERVATION_OWN` |
| API | `GET/POST /api/me/reservations`, `DELETE /api/me/reservations/{id}` |
| Tiền điều kiện | Đăng nhập với quyền `RESERVATION_OWN`, có hồ sơ độc giả. |
| Hậu điều kiện | Đặt trước ở trạng thái WAITING, READY, FULFILLED, CANCELLED hoặc EXPIRED tùy diễn biến. |

**Luồng chính**

1. Độc giả mở trang chi tiết sách còn 0 bản sẵn sàng và chọn Đặt trước.
2. Frontend gọi `POST /api/me/reservations` với `{ bookId }`.
3. Hệ thống kiểm tra điều kiện, tạo đặt trước trạng thái WAITING, xếp cuối hàng đợi theo thời gian đặt, ghi nhật ký RESERVE.
4. Khi có bản sao trả về, đặt trước đứng đầu chuyển READY, độc giả nhận thông báo RESERVATION_READY và có `holdDays` ngày đến mượn.
5. Độc giả xem danh sách ở `GET /api/me/reservations`; có thể hủy bằng `DELETE /api/me/reservations/{id}` (nhật ký CANCEL).

**Luồng thay thế và ngoại lệ**

- Sách còn bản sẵn sàng: 400 `Sách vẫn còn bản sẵn sàng, bạn có thể đến thư viện mượn trực tiếp`.
- Đã đặt trước sách này: 400 `Bạn đã đặt trước sách này`; đang mượn sách này: 400 `Bạn đang mượn sách này nên không thể đặt trước`.
- Sách hoặc hồ sơ không tồn tại: 404 `Không tìm thấy sách` / `Không tìm thấy hồ sơ độc giả`.
- Hủy đặt trước đã hết hiệu lực: 400 `Đặt trước này không còn hiệu lực nên không thể hủy`; không tìm thấy: 404 `Không tìm thấy đặt trước`.
- Quá `holdDays` mà chưa đến mượn: job 00:05 chuyển EXPIRED và nhả sách cho người kế tiếp.
- Thiếu quyền: 403.

## 10. UC22 – Gia hạn sách

| Mục | Nội dung |
|---|---|
| Mã | UC22 |
| Tên | Gia hạn sách |
| Actor | Độc giả |
| Mô tả | Độc giả gia hạn trực tuyến một cuốn đang mượn. |
| Quyền cần có | `LOAN_RENEW_OWN` |
| API | `GET /api/me/loans`, `POST /api/me/loans/{loanItemId}/renew` |
| Tiền điều kiện | Đăng nhập với quyền `LOAN_RENEW_OWN`; có lượt mượn đang mở; màn hình `/ca-nhan`. |
| Hậu điều kiện | Hạn trả mới được lưu, `renewCount` tăng. |

**Luồng chính**

1. Độc giả xem sách đang mượn (`GET /api/me/loans?status=ACTIVE`), cuốn nào `canRenew=true` thì có nút Gia hạn.
2. Độc giả chọn Gia hạn; frontend gọi `POST /api/me/loans/{loanItemId}/renew`.
3. Hệ thống kiểm tra điều kiện, cộng `loanDays` ngày vào hạn trả, tăng `renewCount`, ghi nhật ký RENEW.
4. Hệ thống trả MyLoan với hạn trả mới.

**Luồng thay thế và ngoại lệ**

- Lượt mượn không thuộc độc giả hoặc không có: 404 `Không tìm thấy lượt mượn`.
- Đã trả: 400 `Sách đã được trả, không thể gia hạn`.
- Quá hạn: 400 `Sách đã quá hạn, không thể gia hạn`.
- Hết số lần: 400 `Đã gia hạn tối đa 1 lần` (số theo `maxRenewals`).
- Có người đặt trước: 400 `Có người đặt trước sách này nên không thể gia hạn`.
- Thiếu quyền: 403.

## 11. UC24 – Thu tiền phạt

| Mục | Nội dung |
|---|---|
| Mã | UC24 |
| Tên | Thu tiền phạt |
| Actor | Thủ thư, Độc giả |
| Mô tả | Thủ thư xem khoản phạt, ghi nhận độc giả đã nộp tiền và in biên nhận PDF. |
| Quyền cần có | `FINE_MANAGE` |
| API | `GET /api/fines`, `POST /api/fines/{id}/pay`, `GET /api/fines/{id}/receipt` |
| Tiền điều kiện | Đăng nhập với quyền `FINE_MANAGE`; màn hình `/phat`; có khoản phạt UNPAID. |
| Hậu điều kiện | Khoản phạt PAID; nếu độc giả không còn khoản UNPAID thì đủ điều kiện mượn lại. |

**Luồng chính**

1. Thủ thư lọc khoản phạt theo trạng thái và độc giả (`GET /api/fines?status=UNPAID&readerId=`).
2. Độc giả nộp tiền mặt tại quầy.
3. Thủ thư chọn Ghi nhận đã thu; frontend gọi `POST /api/fines/{id}/pay`.
4. Hệ thống khóa dòng, chuyển PAID, ghi `paidAt`, `collectedBy`, ghi nhật ký PAY.
5. Thủ thư tải biên nhận `GET /api/fines/{id}/receipt` (PDF) đưa cho độc giả.

**Luồng thay thế và ngoại lệ**

- Không tìm thấy khoản phạt: 404 `Không tìm thấy khoản phạt`.
- Khoản phạt đã thu: 409 `Khoản phạt này đã được thu tiền`.
- Xin biên nhận khi chưa thu: 400 `Khoản phạt chưa được thu tiền nên chưa có biên nhận`.
- Thiếu quyền: 403.

## 12. UC26 – Xuất báo cáo

| Mục | Nội dung |
|---|---|
| Mã | UC26 |
| Tên | Xuất báo cáo |
| Actor | Thủ thư, Admin |
| Mô tả | Xem dashboard và xuất báo cáo PDF hoặc Excel theo kỳ. |
| Quyền cần có | `REPORT_VIEW` |
| API | `GET /api/dashboard/*`, `GET /api/reports/*`, `GET /api/loans/export` |
| Tiền điều kiện | Đăng nhập với quyền `REPORT_VIEW`; màn hình `/bao-cao`. |
| Hậu điều kiện | Không đổi dữ liệu; người dùng nhận file PDF hoặc Excel. |

**Luồng chính**

1. Hệ thống hiển thị dashboard (`GET /api/dashboard/summary`, `loans-by-month`, `top-books`, `category-share`).
2. Người dùng chọn loại báo cáo (mượn trả, quá hạn, tiền phạt), khoảng thời gian `from`, `to` và định dạng `pdf` hoặc `xlsx`.
3. Frontend gọi `GET /api/reports/loans|overdue|fines?...&format=...`.
4. Backend sinh file, trả với `Content-Disposition: attachment`; trình duyệt tải về.

**Luồng thay thế và ngoại lệ**

- Tham số ngày sai hoặc `format` không hợp lệ: 400 kèm thông báo lỗi.
- Không có dữ liệu trong kỳ: file chỉ có tiêu đề và tổng bằng 0.
- Thiếu quyền: 403 (Độc giả không thấy mục báo cáo).
