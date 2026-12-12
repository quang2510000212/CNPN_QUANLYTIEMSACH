# ERD cơ sở dữ liệu PostgreSQL

Sơ đồ quan hệ thực thể của hệ thống thư viện, gồm bảng phân quyền (`V1__rbac_permissions.sql`) và bảng nghiệp vụ (`V2__domain_schema.sql`). Tài khoản, mật khẩu và vai trò người dùng lưu ở Keycloak, không có trong PostgreSQL; hai bảng nghiệp vụ tham chiếu người dùng bằng `keycloak_user_id` (không có khóa ngoại).

```mermaid
erDiagram
    permissions ||--o{ role_permissions : "gán cho vai trò"

    categories ||--o{ books : "phân loại"
    publishers ||--o{ books : "xuất bản"
    books ||--o{ book_authors : ""
    authors ||--o{ book_authors : ""
    books ||--o{ book_copies : "có bản sao"

    readers ||--o{ loans : "mượn"
    loans ||--|{ loan_items : "gồm"
    book_copies ||--o{ loan_items : "được mượn"
    books ||--o{ reservations : "được đặt trước"
    readers ||--o{ reservations : "đặt trước"
    readers ||--o{ fines : "bị phạt"
    loan_items ||--o{ fines : "phát sinh"
    readers ||--o{ notifications : "nhận"

    permissions {
        bigint id PK
        varchar code UK
        varchar module
        varchar description
    }
    role_permissions {
        varchar role_name PK
        bigint permission_id PK, FK
    }
    categories {
        bigint id PK
        varchar name UK
        varchar description
    }
    authors {
        bigint id PK
        varchar name UK
        varchar description
    }
    publishers {
        bigint id PK
        varchar name UK
        varchar description
    }
    books {
        bigint id PK
        varchar isbn UK
        varchar title
        bigint category_id FK
        bigint publisher_id FK
        int publish_year
        text description
        bigint price
        varchar cover_filename
        timestamptz created_at
        timestamptz updated_at
    }
    book_authors {
        bigint book_id PK, FK
        bigint author_id PK, FK
    }
    book_copies {
        bigint id PK
        varchar barcode UK
        bigint book_id FK
        varchar shelf_location
        varchar status
    }
    readers {
        bigint id PK
        varchar card_number UK
        varchar full_name
        varchar email UK
        varchar phone
        varchar type
        date card_expiry
        varchar status
        varchar keycloak_user_id UK
        timestamptz created_at
    }
    loan_rules {
        int id PK
        int loan_days
        int max_books_student
        int max_books_lecturer
        bigint fine_per_day
        numeric damage_fine_rate
        numeric lost_fine_rate
        int hold_days
        int max_renewals
    }
    loans {
        bigint id PK
        bigint reader_id FK
        timestamptz created_at
        varchar created_by
    }
    loan_items {
        bigint id PK
        bigint loan_id FK
        bigint copy_id FK
        date due_date
        timestamptz returned_at
        varchar condition
        int renew_count
    }
    reservations {
        bigint id PK
        bigint book_id FK
        bigint reader_id FK
        varchar status
        timestamptz created_at
        timestamptz ready_at
        timestamptz hold_until
    }
    fines {
        bigint id PK
        bigint reader_id FK
        bigint loan_item_id FK
        bigint amount
        varchar reason
        varchar status
        timestamptz created_at
        timestamptz paid_at
        varchar collected_by
    }
    notifications {
        bigint id PK
        varchar recipient_keycloak_id
        bigint reader_id FK
        varchar type
        varchar title
        text message
        boolean read
        timestamptz created_at
    }
    audit_logs {
        bigint id PK
        varchar username
        varchar action
        varchar entity_type
        varchar entity_id
        text detail
        varchar ip_address
        timestamptz created_at
    }
```

## Ghi chú quan hệ

- **Sách – tác giả**: n-n qua `book_authors`; xóa sách thì xóa các dòng liên kết (`ON DELETE CASCADE`).
- **Sách – bản sao**: 1-n. Sách là đầu sách (thông tin thư mục), bản sao là cuốn vật lý có `barcode` riêng và `status` (AVAILABLE, BORROWED, RESERVED, DAMAGED, LOST).
- **Phiếu mượn**: `loans` (1 phiếu của 1 độc giả) có nhiều `loan_items`; mỗi dòng gắn một bản sao, hạn trả `due_date`, `returned_at` NULL khi chưa trả, `condition` ghi lúc trả (GOOD, DAMAGED, LOST), `renew_count` đếm số lần gia hạn.
- **Phạt**: `fines.loan_item_id` có thể NULL (khoản phạt không gắn dòng mượn). Lý do OVERDUE, DAMAGED, LOST; trạng thái UNPAID, PAID.
- **Đặt trước**: hàng đợi theo `book_id` và `created_at`; trạng thái WAITING, READY (giữ đến `hold_until`), FULFILLED, CANCELLED, EXPIRED.
- **Độc giả – Keycloak**: `readers.keycloak_user_id` (duy nhất, có thể NULL) liên kết hồ sơ với tài khoản Keycloak; được gán lúc đăng nhập đầu theo email.
- **Thông báo**: gửi theo `recipient_keycloak_id`; `reader_id` tùy chọn.
- **Phân quyền**: `role_permissions.role_name` là tên realm role trong Keycloak (ADMIN, LIBRARIAN, READER, ...), không phải khóa ngoại.
- **loan_rules** chỉ có một dòng (`id = 1`, ràng buộc CHECK); **audit_logs** không có khóa ngoại để giữ nhật ký khi dữ liệu gốc bị xóa.
- Mã thẻ độc giả (`DG` + 6 số) sinh từ sequence `reader_card_seq`.
