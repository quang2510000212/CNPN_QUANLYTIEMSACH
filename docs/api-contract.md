# API contract – Thư viện RBAC

Hợp đồng chung giữa `frontend/` (ReactJS) và `backend/` (Spring Boot). **Hai bên phải theo đúng tên đường dẫn, tên trường và mã quyền ở đây.** Đổi hợp đồng phải sửa file này trong cùng commit và báo điều phối.

Swagger thực tế: `http://localhost:8081/swagger-ui.html` (springdoc sinh từ code).

## Quy ước chung

- Base URL: `http://localhost:8081`, mọi API dưới `/api`. JSON UTF-8. Ngày giờ ISO-8601 (`2026-12-14T09:00:00Z`), ngày `2026-12-14`. Tiền: số nguyên VND.
- Xác thực: `Authorization: Bearer <access token Keycloak>`. Đường dẫn ghi **(public)** thì không cần token.
- Quyền: ghi trong ngoặc vuông, ví dụ **[BOOK_MANAGE]** → `@PreAuthorize("hasAuthority('BOOK_MANAGE')")`. Không ghi = chỉ cần đăng nhập.
- Phân trang: `?page=0&size=20&sort=title,asc` → 
  ```json
  { "content": [...], "page": 0, "size": 20, "totalElements": 135, "totalPages": 7 }
  ```
- Lỗi:
  ```json
  { "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Mô tả lỗi tiếng Việt", "path": "/api/books",
    "fieldErrors": [{ "field": "isbn", "message": "ISBN đã tồn tại" }] }
  ```
  400 dữ liệu sai / vi phạm quy tắc nghiệp vụ, 401 chưa đăng nhập, 403 thiếu quyền, 404 không tìm thấy, 409 xung đột (trùng, đang được dùng).
- File tải về: `Content-Disposition: attachment; filename="..."`, xlsx `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`, pdf `application/pdf`.

## Mã quyền

| Mã | Module | ADMIN | LIBRARIAN | READER |
|---|---|:-:|:-:|:-:|
| BOOK_VIEW | Sách | ✓ | ✓ | ✓ |
| BOOK_MANAGE | Sách | ✓ | ✓ | |
| BOOK_IMPORT | Sách (import/export) | ✓ | ✓ | |
| READER_VIEW | Độc giả | ✓ | ✓ | |
| READER_MANAGE | Độc giả | ✓ | ✓ | |
| LOAN_CREATE | Mượn trả | ✓ | ✓ | |
| LOAN_RETURN | Mượn trả | ✓ | ✓ | |
| LOAN_VIEW_OWN | Mượn trả (bản thân) | ✓ | | ✓ |
| LOAN_RENEW_OWN | Mượn trả (bản thân) | ✓ | | ✓ |
| RESERVATION_OWN | Đặt trước (bản thân) | ✓ | | ✓ |
| FINE_MANAGE | Phạt | ✓ | ✓ | |
| REPORT_VIEW | Dashboard, báo cáo | ✓ | ✓ | |
| USER_MANAGE | Người dùng | ✓ | | |
| ROLE_MANAGE | Vai trò, ma trận quyền, cấu hình quy định mượn | ✓ | | |
| AUDIT_VIEW | Nhật ký | ✓ | | |

## 1. Người dùng hiện tại

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/me` | `{ id, username, email, fullName, roles[], permissions[], readerId }` — `readerId` là id hồ sơ độc giả (null nếu không phải độc giả). Lần đầu người có role READER gọi, backend tự tạo hồ sơ độc giả từ token (mã thẻ tự sinh `DG` + 6 số, loại STUDENT, hạn thẻ 1 năm). |
| GET | `/api/me/permissions` | `string[]` |
| GET | `/api/me/profile` | Reader (mục 5) của chính mình; 404 nếu không phải độc giả |
| PUT | `/api/me/profile` | `{ fullName, phone }` → Reader |
| GET | `/api/me/loans?status=ACTIVE\|RETURNED` [LOAN_VIEW_OWN] | `MyLoan[]`: `{ loanItemId, loanId, book: { id, title, coverUrl }, copyBarcode, borrowedAt, dueDate, returnedAt, daysLeft, overdue, renewCount, canRenew }` |
| POST | `/api/me/loans/{loanItemId}/renew` [LOAN_RENEW_OWN] | → MyLoan. Lỗi 400 nếu đã gia hạn đủ số lần, quá hạn, hoặc có người đặt trước |
| GET | `/api/me/fines` [LOAN_VIEW_OWN] | `Fine[]` |
| GET | `/api/me/reservations` [RESERVATION_OWN] | `Reservation[]` |
| POST | `/api/me/reservations` [RESERVATION_OWN] | `{ bookId }` → Reservation. 400 nếu sách còn bản sẵn sàng hoặc đã đặt |
| DELETE | `/api/me/reservations/{id}` [RESERVATION_OWN] | Hủy đặt trước |
| GET | `/api/me/recommendations?limit=10` | `BookSummary[]` gợi ý |

## 2. Quản trị vai trò và ma trận quyền

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/roles` [ROLE_MANAGE hoặc USER_MANAGE] | `[{ name, description, system }]` — realm role Keycloak (bỏ `default-roles-*`, `offline_access`, `uma_authorization`); `system=true` với ADMIN, LIBRARIAN, READER |
| POST | `/api/admin/roles` [ROLE_MANAGE] | `{ name, description }` (name: `^[A-Z][A-Z0-9_]{2,30}$`) → Role; 409 nếu trùng |
| PUT | `/api/admin/roles/{name}` [ROLE_MANAGE] | `{ description }` → Role |
| DELETE | `/api/admin/roles/{name}` [ROLE_MANAGE] | 400 nếu là vai trò hệ thống; xóa cả dòng role_permissions |
| GET | `/api/admin/permissions` [ROLE_MANAGE] | `[{ id, code, module, description }]` |
| GET | `/api/admin/role-permissions` [ROLE_MANAGE] | `{ roles: Role[], permissions: Permission[], matrix: { "ADMIN": ["BOOK_VIEW", ...], ... } }` |
| PUT | `/api/admin/role-permissions/{roleName}` [ROLE_MANAGE] | `{ permissions: string[] }` → `{ role, permissions[] }`. Không được bỏ ROLE_MANAGE khỏi ADMIN (400). Xóa cache quyền. |

## 3. Quản trị người dùng (qua Keycloak Admin API)

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/users?search=&role=&enabled=&page=0&size=20` [USER_MANAGE] | Page của `{ id, username, email, firstName, lastName, enabled, roles[], createdAt }` |
| POST | `/api/admin/users` [USER_MANAGE] | `{ username, email, firstName, lastName, password, roles[] }` → User (password tạm, bắt đổi khi đăng nhập) |
| PUT | `/api/admin/users/{id}` [USER_MANAGE] | `{ email, firstName, lastName }` → User |
| PUT | `/api/admin/users/{id}/enabled` [USER_MANAGE] | `{ enabled }` → User. 400 nếu tự khóa chính mình |
| PUT | `/api/admin/users/{id}/roles` [USER_MANAGE] | `{ roles: string[] }` → User |
| POST | `/api/admin/users/{id}/reset-password` [USER_MANAGE] | Gửi email đặt lại mật khẩu → 204 |

## 4. Nhật ký hoạt động

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/admin/audit-logs?username=&action=&from=&to=&page=` [AUDIT_VIEW] | Page của `{ id, username, action, entityType, entityId, detail, ipAddress, createdAt }`. `action`: LOGIN, LOGIN_ERROR, CREATE, UPDATE, DELETE, BORROW, RETURN, PERMISSION_CHANGE, ... |

## 5. Danh mục, sách, bản sao

```
Category/Author/Publisher = { id, name, description }
BookSummary = { id, isbn, title, authors: [{id, name}], category: {id, name}, publisher: {id, name},
                publishYear, coverUrl, totalCopies, availableCopies }
BookDetail  = BookSummary + { description, price, createdAt, updatedAt }
Copy        = { id, bookId, barcode, shelfLocation, status }   status: AVAILABLE | BORROWED | RESERVED | DAMAGED | LOST
```

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/categories`, `/api/authors`, `/api/publishers` (public) | Danh sách đầy đủ, sắp theo tên |
| POST / PUT `{id}` / DELETE `{id}` | `/api/categories`, `/api/authors`, `/api/publishers` [BOOK_MANAGE] | `{ name, description }`; DELETE 409 nếu đang được sách dùng |
| GET | `/api/books?keyword=&categoryId=&authorId=&publisherId=&yearFrom=&yearTo=&available=true&page=&size=&sort=` (public) | Page BookSummary. `keyword` tìm theo tên, tác giả, ISBN (không phân biệt hoa thường, có thể không dấu) |
| GET | `/api/books/{id}` (public) | BookDetail |
| POST | `/api/books` [BOOK_MANAGE] | `{ isbn, title, authorIds[], categoryId, publisherId, publishYear, description, price }` → BookDetail; 409 trùng ISBN |
| PUT | `/api/books/{id}` [BOOK_MANAGE] | như POST |
| DELETE | `/api/books/{id}` [BOOK_MANAGE] | 409 nếu có bản sao đang mượn hoặc sách đã có lịch sử mượn/đặt trước |
| POST | `/api/books/{id}/cover` [BOOK_MANAGE] | multipart `file` (jpg/png, ≤ 2MB) → `{ coverUrl }` |
| GET | `/api/files/covers/{filename}` (public) | Ảnh bìa |
| GET | `/api/books/{id}/similar?limit=6` (public) | BookSummary[] cùng thể loại/tác giả |
| GET | `/api/books/{id}/copies` [BOOK_VIEW] | Copy[] |
| POST | `/api/books/{id}/copies` [BOOK_MANAGE] | `{ barcode, shelfLocation }` → Copy; 409 trùng barcode |
| PUT | `/api/copies/{id}` [BOOK_MANAGE] | `{ shelfLocation, status }` → Copy (không đổi tay sang/khỏi BORROWED) |
| DELETE | `/api/copies/{id}` [BOOK_MANAGE] | 409 nếu đang mượn hoặc đã có lịch sử mượn |
| GET | `/api/books/import/template` [BOOK_IMPORT] | File xlsx mẫu (cột: ISBN, Tên sách, Tác giả (phân cách ;), Thể loại, NXB, Năm XB, Giá, Mô tả, Số bản) |
| POST | `/api/books/import?skipErrors=false` [BOOK_IMPORT] | multipart `file` → `{ imported, skipped, errors: [{ row, message }] }`. Không skipErrors: có lỗi thì không ghi gì |
| GET | `/api/books/export?<bộ lọc như /api/books>` [BOOK_IMPORT] | xlsx |

## 6. Độc giả

```
Reader = { id, cardNumber, fullName, email, phone, type, cardExpiry, status, keycloakUserId, activeLoans, unpaidFines, createdAt }
type: STUDENT | LECTURER     status: ACTIVE | LOCKED
activeLoans: số sách đang mượn · unpaidFines: SỐ KHOẢN phạt chưa đóng (không phải tiền)
```

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/readers?keyword=&type=&status=&page=` [READER_VIEW] | Page Reader (keyword: mã thẻ, tên, email) |
| GET | `/api/readers/{id}` [READER_VIEW] | Reader |
| POST | `/api/readers` [READER_MANAGE] | `{ fullName, email, phone, type, cardExpiry }` → Reader (mã thẻ tự sinh) |
| PUT | `/api/readers/{id}` [READER_MANAGE] | `{ fullName, email, phone, type, cardExpiry }` |
| PUT | `/api/readers/{id}/extend` [READER_MANAGE] | `{ months }` → Reader |
| PUT | `/api/readers/{id}/lock` [READER_MANAGE] | `{ locked }` → Reader |
| GET | `/api/readers/export?<bộ lọc>` [READER_VIEW] | xlsx |

## 7. Mượn – trả, đặt trước, phạt

```
LoanRules = { loanDays, maxBooksStudent, maxBooksLecturer, finePerDay, damageFineRate, lostFineRate, holdDays, maxRenewals }
            mặc định 14, 5, 10, 5000, 0.5, 1.0, 3, 1
LoanItem  = { id, copyId, copyBarcode, book: {id, title}, dueDate, returnedAt, condition, renewCount }
Loan      = { id, reader: {id, cardNumber, fullName}, items: LoanItem[], createdAt, createdBy }
Reservation = { id, book: {id, title}, reader: {id, fullName, cardNumber}, status, queuePosition, createdAt, holdUntil }
              status: WAITING | READY | FULFILLED | CANCELLED | EXPIRED
Fine      = { id, reader: {id, fullName, cardNumber}, loanItemId, bookTitle, amount, reason, status, createdAt, paidAt, collectedBy }
            reason: OVERDUE | DAMAGED | LOST     status: UNPAID | PAID
```

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/loan-rules` | LoanRules |
| PUT | `/api/loan-rules` [ROLE_MANAGE] | LoanRules |
| GET | `/api/loans/check?cardNumber=` [LOAN_CREATE] | `{ reader: Reader, eligible, reasons[], activeLoans, maxBooks, unpaidFines (số khoản) }` — lý do: thẻ hết hạn, thẻ khóa, vượt số sách, còn nợ phạt |
| POST | `/api/loans` [LOAN_CREATE] | `{ readerId, barcodes[] }` → Loan. 400 kèm lý do nếu không đủ điều kiện hoặc bản sao không AVAILABLE (READY chỉ cho đúng người đặt) |
| GET | `/api/loans?readerId=&status=ACTIVE\|RETURNED&overdue=true&page=` [LOAN_CREATE] | Page Loan |
| GET | `/api/loans/{id}` [LOAN_CREATE] | Loan |
| GET | `/api/loan-items/by-barcode/{barcode}` [LOAN_RETURN] | `{ loanItem, loan, reader: {id, fullName, cardNumber}, overdueDays, estimatedFine (chỉ phạt trễ hạn) }` của lượt mượn đang mở |
| POST | `/api/loans/return` [LOAN_RETURN] | `{ items: [{ loanItemId, condition: GOOD\|DAMAGED\|LOST }] }` → `{ returned: LoanItem[], fines: Fine[] }`. Phạt trễ = ngày trễ × finePerDay; hư hỏng/mất = giá sách × rate. Bản sao chuyển AVAILABLE hoặc READY cho người đặt đầu hàng đợi |
| GET | `/api/loans/export?<bộ lọc>` [REPORT_VIEW] | xlsx |
| GET | `/api/reservations?status=&page=` [LOAN_CREATE] | Page Reservation |
| GET | `/api/fines?status=&readerId=&page=` [FINE_MANAGE] | Page Fine |
| POST | `/api/fines/{id}/pay` [FINE_MANAGE] | → Fine (PAID) |
| GET | `/api/fines/{id}/receipt` [FINE_MANAGE] | PDF biên nhận (400 nếu khoản phạt chưa PAID) |

## 8. Thông báo

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/notifications?unreadOnly=false&page=` | Page `{ id, type, title, message, read, createdAt }` (type: DUE_SOON, OVERDUE, RESERVATION_READY, SYSTEM) |
| GET | `/api/notifications/unread-count` | `{ count }` |
| POST | `/api/notifications/{id}/read` | 204 |
| POST | `/api/notifications/read-all` | 204 |

Job hằng ngày 07:00: nhắc trước 2 ngày (DUE_SOON), ngày đầu quá hạn (OVERDUE) – lưu thông báo + gửi email. Job 00:05: hủy đặt trước READY quá `holdDays` (EXPIRED) và nhả bản sao.

## 9. Dashboard và báo cáo [REPORT_VIEW]

| Method | Path | Mô tả |
|---|---|---|
| GET | `/api/dashboard/summary` | `{ totalTitles, totalCopies, activeLoans, overdueLoans, activeReaders, unpaidFinesTotal }` |
| GET | `/api/dashboard/loans-by-month?months=12` | `[{ month: "2026-01", count }]` |
| GET | `/api/dashboard/top-books?limit=10` | `[{ bookId, title, count }]` |
| GET | `/api/dashboard/category-share` | `[{ category, count }]` |
| GET | `/api/reports/loans?from=&to=&format=pdf\|xlsx` | Thống kê mượn trả theo kỳ |
| GET | `/api/reports/overdue?format=pdf\|xlsx` | Danh sách quá hạn hiện tại |
| GET | `/api/reports/fines?from=&to=&format=pdf\|xlsx` | Tổng tiền phạt theo kỳ |

## Trang frontend ↔ quyền

| Route | Quyền | Nội dung |
|---|---|---|
| `/` | public | Trang chủ, ô tìm sách, sách mới, gợi ý (đăng nhập) |
| `/tra-cuu`, `/sach/:id` | public | Tra cứu, chi tiết sách, sách tương tự, nút đặt trước |
| `/ca-nhan` | đăng nhập (READER) | Hồ sơ, sách đang mượn, gia hạn, lịch sử, phạt, đặt trước |
| `/sach` | BOOK_VIEW (sửa: BOOK_MANAGE) | Quản lý sách, bản sao, import/export |
| `/danh-muc` | BOOK_MANAGE | Thể loại, tác giả, NXB |
| `/doc-gia` | READER_VIEW | Quản lý độc giả |
| `/muon-tra/muon` | LOAN_CREATE | Lập phiếu mượn |
| `/muon-tra/tra` | LOAN_RETURN | Trả sách |
| `/muon-tra/phieu` | LOAN_CREATE | Danh sách phiếu mượn, đặt trước |
| `/phat` | FINE_MANAGE | Khoản phạt, thu tiền, biên nhận |
| `/bao-cao` | REPORT_VIEW | Dashboard, xuất báo cáo |
| `/quan-tri/vai-tro` | ROLE_MANAGE | Vai trò, ma trận quyền, quy định mượn |
| `/quan-tri/nguoi-dung` | USER_MANAGE | Người dùng |
| `/quan-tri/nhat-ky` | AUDIT_VIEW | Nhật ký |
