-- Ma trận phân quyền: vai trò (realm role Keycloak) x quyền chi tiết
-- Tài khoản, mật khẩu, vai trò của người dùng do Keycloak quản lý.

CREATE TABLE permissions (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(64)  NOT NULL UNIQUE,
    module      VARCHAR(64)  NOT NULL,
    description VARCHAR(255) NOT NULL
);

CREATE TABLE role_permissions (
    role_name     VARCHAR(64) NOT NULL,
    permission_id BIGINT      NOT NULL REFERENCES permissions (id) ON DELETE CASCADE,
    PRIMARY KEY (role_name, permission_id)
);

CREATE INDEX idx_role_permissions_role ON role_permissions (role_name);

INSERT INTO permissions (code, module, description) VALUES
    ('BOOK_VIEW',        'Sách',      'Xem danh mục sách'),
    ('BOOK_MANAGE',      'Sách',      'Thêm, sửa, xóa sách, danh mục, bản sao'),
    ('BOOK_IMPORT',      'Sách',      'Import/export sách Excel'),
    ('READER_VIEW',      'Độc giả',   'Xem danh sách độc giả'),
    ('READER_MANAGE',    'Độc giả',   'Thêm, sửa, khóa độc giả và thẻ'),
    ('LOAN_CREATE',      'Mượn trả',  'Lập phiếu mượn'),
    ('LOAN_RETURN',      'Mượn trả',  'Ghi nhận trả sách'),
    ('LOAN_VIEW_OWN',    'Mượn trả',  'Xem lịch sử mượn của bản thân'),
    ('LOAN_RENEW_OWN',   'Mượn trả',  'Gia hạn sách của bản thân'),
    ('RESERVATION_OWN',  'Mượn trả',  'Đặt trước sách'),
    ('FINE_MANAGE',      'Phạt',      'Quản lý và thu tiền phạt'),
    ('REPORT_VIEW',      'Báo cáo',   'Xem dashboard, xuất báo cáo'),
    ('USER_MANAGE',      'Hệ thống',  'Quản lý tài khoản người dùng'),
    ('ROLE_MANAGE',      'Hệ thống',  'Quản lý vai trò và ma trận quyền'),
    ('AUDIT_VIEW',       'Hệ thống',  'Xem nhật ký hoạt động');

-- ADMIN: toàn quyền
INSERT INTO role_permissions (role_name, permission_id)
SELECT 'ADMIN', id FROM permissions;

-- LIBRARIAN: nghiệp vụ thư viện
INSERT INTO role_permissions (role_name, permission_id)
SELECT 'LIBRARIAN', id FROM permissions
WHERE code IN ('BOOK_VIEW', 'BOOK_MANAGE', 'BOOK_IMPORT', 'READER_VIEW', 'READER_MANAGE',
               'LOAN_CREATE', 'LOAN_RETURN', 'FINE_MANAGE', 'REPORT_VIEW');

-- READER: tra cứu và thao tác của bản thân
INSERT INTO role_permissions (role_name, permission_id)
SELECT 'READER', id FROM permissions
WHERE code IN ('BOOK_VIEW', 'LOAN_VIEW_OWN', 'LOAN_RENEW_OWN', 'RESERVATION_OWN');
