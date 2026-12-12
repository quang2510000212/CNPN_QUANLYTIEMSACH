# Data dictionary

Từ điển dữ liệu PostgreSQL, tạo bởi Flyway `V1__rbac_permissions.sql` và `V2__domain_schema.sql` (dữ liệu mẫu ở `V3__sample_data.sql`). Quan hệ giữa các bảng xem [erd.md](erd.md). Ngày giờ dùng `TIMESTAMPTZ`; tiền là số nguyên VND.

## 1. permissions

Danh mục quyền chi tiết (V1).

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `code` | VARCHAR(64) | NOT NULL, UNIQUE | Mã quyền, ví dụ BOOK_VIEW |
| `module` | VARCHAR(64) | NOT NULL | Nhóm chức năng |
| `description` | VARCHAR(255) | NOT NULL | Mô tả quyền |

## 2. role_permissions

Ma trận vai trò - quyền (V1). Vai trò là realm role Keycloak.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `role_name` | VARCHAR(64) | PK, NOT NULL | Tên vai trò, ví dụ ADMIN, LIBRARIAN, READER |
| `permission_id` | BIGINT | PK, FK permissions(id), ON DELETE CASCADE | Quyền được gán |

## 3. categories

Thể loại sách.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `name` | VARCHAR(150) | NOT NULL, UNIQUE | Tên thể loại |
| `description` | VARCHAR(500) |  | Mô tả |

## 4. authors

Tác giả.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `name` | VARCHAR(150) | NOT NULL, UNIQUE | Tên tác giả |
| `description` | VARCHAR(500) |  | Giới thiệu |

## 5. publishers

Nhà xuất bản.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `name` | VARCHAR(150) | NOT NULL, UNIQUE | Tên nhà xuất bản |
| `description` | VARCHAR(500) |  | Mô tả |

## 6. books

Đầu sách. Index: lower(title), category_id, publisher_id, publish_year.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `isbn` | VARCHAR(20) | NOT NULL, UNIQUE | Mã ISBN |
| `title` | VARCHAR(255) | NOT NULL | Tên sách |
| `category_id` | BIGINT | NOT NULL, FK categories(id) | Thể loại |
| `publisher_id` | BIGINT | NOT NULL, FK publishers(id) | Nhà xuất bản |
| `publish_year` | INTEGER |  | Năm xuất bản |
| `description` | TEXT |  | Mô tả nội dung |
| `price` | BIGINT | NOT NULL, DEFAULT 0, CHECK >= 0 | Giá sách (VND), dùng tính phạt hư hỏng/mất |
| `cover_filename` | VARCHAR(255) |  | Tên file ảnh bìa |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm tạo |
| `updated_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm cập nhật |

## 7. book_authors

Liên kết n-n giữa sách và tác giả.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `book_id` | BIGINT | PK, FK books(id), ON DELETE CASCADE | Sách |
| `author_id` | BIGINT | PK, FK authors(id) | Tác giả |

## 8. book_copies

Bản sao vật lý của sách.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `barcode` | VARCHAR(30) | NOT NULL, UNIQUE | Mã vạch, ví dụ BC000001 |
| `book_id` | BIGINT | NOT NULL, FK books(id) | Đầu sách |
| `shelf_location` | VARCHAR(100) |  | Vị trí kệ |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'AVAILABLE', CHECK IN (AVAILABLE, BORROWED, RESERVED, DAMAGED, LOST) | Trạng thái bản sao |

## 9. readers

Độc giả (thẻ thư viện). Sequence reader_card_seq sinh mã thẻ.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `card_number` | VARCHAR(20) | NOT NULL, UNIQUE | Mã thẻ DG + 6 số |
| `full_name` | VARCHAR(150) | NOT NULL | Họ tên |
| `email` | VARCHAR(150) | NOT NULL, UNIQUE | Email (dùng liên kết với tài khoản Keycloak) |
| `phone` | VARCHAR(20) |  | Số điện thoại |
| `type` | VARCHAR(20) | NOT NULL, DEFAULT 'STUDENT', CHECK IN (STUDENT, LECTURER) | Loại độc giả |
| `card_expiry` | DATE | NOT NULL | Ngày hết hạn thẻ |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'ACTIVE', CHECK IN (ACTIVE, LOCKED) | Trạng thái thẻ |
| `keycloak_user_id` | VARCHAR(64) | UNIQUE, NULL được | Id người dùng Keycloak (sub), NULL khi chưa đăng nhập |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm tạo |

## 10. loan_rules

Quy định mượn, chỉ một dòng (id = 1).

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | INTEGER | PK, CHECK id = 1 | Luôn bằng 1 |
| `loan_days` | INTEGER | NOT NULL, CHECK > 0 | Số ngày mượn (mặc định 14) |
| `max_books_student` | INTEGER | NOT NULL, CHECK > 0 | Số sách tối đa của sinh viên (5) |
| `max_books_lecturer` | INTEGER | NOT NULL, CHECK > 0 | Số sách tối đa của giảng viên (10) |
| `fine_per_day` | BIGINT | NOT NULL, CHECK >= 0 | Tiền phạt mỗi ngày trễ, VND (5000) |
| `damage_fine_rate` | NUMERIC(4,2) | NOT NULL, CHECK >= 0 | Hệ số phạt hư hỏng nhân giá sách (0.50) |
| `lost_fine_rate` | NUMERIC(4,2) | NOT NULL, CHECK >= 0 | Hệ số phạt mất nhân giá sách (1.00) |
| `hold_days` | INTEGER | NOT NULL, CHECK > 0 | Số ngày giữ sách đặt trước (3) |
| `max_renewals` | INTEGER | NOT NULL, CHECK >= 0 | Số lần gia hạn tối đa (1) |

## 11. loans

Phiếu mượn.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `reader_id` | BIGINT | NOT NULL, FK readers(id) | Độc giả mượn |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Ngày lập phiếu |
| `created_by` | VARCHAR(100) | NOT NULL | Username thủ thư lập phiếu |

## 12. loan_items

Từng cuốn trong phiếu mượn. Index một phần cho due_date của sách chưa trả.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `loan_id` | BIGINT | NOT NULL, FK loans(id), ON DELETE CASCADE | Phiếu mượn |
| `copy_id` | BIGINT | NOT NULL, FK book_copies(id) | Bản sao được mượn |
| `due_date` | DATE | NOT NULL | Hạn trả |
| `returned_at` | TIMESTAMPTZ | NULL được | Thời điểm trả, NULL nếu đang mượn |
| `condition` | VARCHAR(20) | NULL được, CHECK IN (GOOD, DAMAGED, LOST) | Tình trạng khi trả |
| `renew_count` | INTEGER | NOT NULL, DEFAULT 0, CHECK >= 0 | Số lần đã gia hạn |

## 13. reservations

Đặt trước sách.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `book_id` | BIGINT | NOT NULL, FK books(id) | Sách được đặt |
| `reader_id` | BIGINT | NOT NULL, FK readers(id) | Độc giả đặt |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'WAITING', CHECK IN (WAITING, READY, FULFILLED, CANCELLED, EXPIRED) | Trạng thái |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm đặt (xác định thứ tự hàng đợi) |
| `ready_at` | TIMESTAMPTZ | NULL được | Thời điểm sách sẵn sàng |
| `hold_until` | TIMESTAMPTZ | NULL được | Giữ sách đến hết thời điểm này |

## 14. fines

Khoản phạt.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `reader_id` | BIGINT | NOT NULL, FK readers(id) | Độc giả bị phạt |
| `loan_item_id` | BIGINT | FK loan_items(id), NULL được | Dòng mượn phát sinh phạt |
| `amount` | BIGINT | NOT NULL, CHECK >= 0 | Số tiền (VND) |
| `reason` | VARCHAR(20) | NOT NULL, CHECK IN (OVERDUE, DAMAGED, LOST) | Lý do phạt |
| `status` | VARCHAR(20) | NOT NULL, DEFAULT 'UNPAID', CHECK IN (UNPAID, PAID) | Trạng thái thu tiền |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm phát sinh |
| `paid_at` | TIMESTAMPTZ | NULL được | Thời điểm thu tiền |
| `collected_by` | VARCHAR(100) | NULL được | Username thủ thư thu tiền |

## 15. notifications

Thông báo cho người dùng.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `recipient_keycloak_id` | VARCHAR(64) | NOT NULL | Id Keycloak của người nhận |
| `reader_id` | BIGINT | FK readers(id), NULL được | Độc giả liên quan |
| `type` | VARCHAR(30) | NOT NULL, CHECK IN (DUE_SOON, OVERDUE, RESERVATION_READY, SYSTEM) | Loại thông báo |
| `title` | VARCHAR(255) | NOT NULL | Tiêu đề |
| `message` | TEXT | NOT NULL | Nội dung |
| `read` | BOOLEAN | NOT NULL, DEFAULT FALSE | Đã đọc |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm tạo |

## 16. audit_logs

Nhật ký hoạt động.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGSERIAL | PK | Khóa chính |
| `username` | VARCHAR(100) | NOT NULL | Người thực hiện |
| `action` | VARCHAR(50) | NOT NULL | Hành động: LOGIN, CREATE, UPDATE, DELETE, BORROW, RETURN, PERMISSION_CHANGE, ... |
| `entity_type` | VARCHAR(50) | NULL được | Loại đối tượng bị tác động |
| `entity_id` | VARCHAR(64) | NULL được | Id đối tượng |
| `detail` | TEXT | NULL được | Chi tiết |
| `ip_address` | VARCHAR(64) | NULL được | Địa chỉ IP |
| `created_at` | TIMESTAMPTZ | NOT NULL, DEFAULT now() | Thời điểm ghi |
