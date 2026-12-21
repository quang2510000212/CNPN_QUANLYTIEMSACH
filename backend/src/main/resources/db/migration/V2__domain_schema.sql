-- Lược đồ nghiệp vụ thư viện: danh mục, sách, độc giả, mượn trả, phạt, thông báo, nhật ký.

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(500)
);

CREATE TABLE authors (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(500)
);

CREATE TABLE publishers (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL UNIQUE,
    description VARCHAR(500)
);

CREATE TABLE books (
    id             BIGSERIAL PRIMARY KEY,
    isbn           VARCHAR(20)  NOT NULL UNIQUE,
    title          VARCHAR(255) NOT NULL,
    category_id    BIGINT       NOT NULL REFERENCES categories (id),
    publisher_id   BIGINT       NOT NULL REFERENCES publishers (id),
    publish_year   INTEGER,
    description    TEXT,
    price          BIGINT       NOT NULL DEFAULT 0 CHECK (price >= 0),
    cover_filename VARCHAR(255),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_books_title_lower ON books (lower(title));
CREATE INDEX idx_books_category ON books (category_id);
CREATE INDEX idx_books_publisher ON books (publisher_id);
CREATE INDEX idx_books_publish_year ON books (publish_year);

CREATE TABLE book_authors (
    book_id   BIGINT NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    author_id BIGINT NOT NULL REFERENCES authors (id),
    PRIMARY KEY (book_id, author_id)
);

CREATE INDEX idx_book_authors_author ON book_authors (author_id);

CREATE TABLE book_copies (
    id             BIGSERIAL PRIMARY KEY,
    barcode        VARCHAR(30) NOT NULL UNIQUE,
    book_id        BIGINT      NOT NULL REFERENCES books (id),
    shelf_location VARCHAR(100),
    status         VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
        CONSTRAINT ck_book_copies_status CHECK (status IN ('AVAILABLE', 'BORROWED', 'RESERVED', 'DAMAGED', 'LOST'))
);

CREATE INDEX idx_book_copies_book ON book_copies (book_id);
CREATE INDEX idx_book_copies_status ON book_copies (status);

-- Mã thẻ độc giả tự sinh: DG + 6 số
CREATE SEQUENCE reader_card_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE readers (
    id               BIGSERIAL PRIMARY KEY,
    card_number      VARCHAR(20)  NOT NULL UNIQUE,
    full_name        VARCHAR(150) NOT NULL,
    email            VARCHAR(150) NOT NULL UNIQUE,
    phone            VARCHAR(20),
    type             VARCHAR(20)  NOT NULL DEFAULT 'STUDENT'
        CONSTRAINT ck_readers_type CHECK (type IN ('STUDENT', 'LECTURER')),
    card_expiry      DATE         NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
        CONSTRAINT ck_readers_status CHECK (status IN ('ACTIVE', 'LOCKED')),
    keycloak_user_id VARCHAR(64)  UNIQUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_readers_full_name ON readers (lower(full_name));

-- Quy định mượn: đúng một dòng (id = 1)
CREATE TABLE loan_rules (
    id                  INTEGER      PRIMARY KEY CHECK (id = 1),
    loan_days           INTEGER      NOT NULL CHECK (loan_days > 0),
    max_books_student   INTEGER      NOT NULL CHECK (max_books_student > 0),
    max_books_lecturer  INTEGER      NOT NULL CHECK (max_books_lecturer > 0),
    fine_per_day        BIGINT       NOT NULL CHECK (fine_per_day >= 0),
    damage_fine_rate    NUMERIC(4,2) NOT NULL CHECK (damage_fine_rate >= 0),
    lost_fine_rate      NUMERIC(4,2) NOT NULL CHECK (lost_fine_rate >= 0),
    hold_days           INTEGER      NOT NULL CHECK (hold_days > 0),
    max_renewals        INTEGER      NOT NULL CHECK (max_renewals >= 0)
);

INSERT INTO loan_rules (id, loan_days, max_books_student, max_books_lecturer, fine_per_day,
                        damage_fine_rate, lost_fine_rate, hold_days, max_renewals)
VALUES (1, 14, 5, 10, 5000, 0.50, 1.00, 3, 1);

CREATE TABLE loans (
    id         BIGSERIAL PRIMARY KEY,
    reader_id  BIGINT       NOT NULL REFERENCES readers (id),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by VARCHAR(100) NOT NULL
);

CREATE INDEX idx_loans_reader ON loans (reader_id);
CREATE INDEX idx_loans_created_at ON loans (created_at);

CREATE TABLE loan_items (
    id          BIGSERIAL PRIMARY KEY,
    loan_id     BIGINT      NOT NULL REFERENCES loans (id) ON DELETE CASCADE,
    copy_id     BIGINT      NOT NULL REFERENCES book_copies (id),
    due_date    DATE        NOT NULL,
    returned_at TIMESTAMPTZ,
    condition   VARCHAR(20)
        CONSTRAINT ck_loan_items_condition CHECK (condition IS NULL OR condition IN ('GOOD', 'DAMAGED', 'LOST')),
    renew_count INTEGER     NOT NULL DEFAULT 0 CHECK (renew_count >= 0)
);

CREATE INDEX idx_loan_items_loan ON loan_items (loan_id);
CREATE INDEX idx_loan_items_copy ON loan_items (copy_id);
CREATE INDEX idx_loan_items_open_due ON loan_items (due_date) WHERE returned_at IS NULL;

CREATE TABLE reservations (
    id         BIGSERIAL PRIMARY KEY,
    book_id    BIGINT      NOT NULL REFERENCES books (id),
    reader_id  BIGINT      NOT NULL REFERENCES readers (id),
    status     VARCHAR(20) NOT NULL DEFAULT 'WAITING'
        CONSTRAINT ck_reservations_status CHECK (status IN ('WAITING', 'READY', 'FULFILLED', 'CANCELLED', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ready_at   TIMESTAMPTZ,
    hold_until TIMESTAMPTZ
);

CREATE INDEX idx_reservations_book_status ON reservations (book_id, status);
CREATE INDEX idx_reservations_reader ON reservations (reader_id);

CREATE TABLE fines (
    id           BIGSERIAL PRIMARY KEY,
    reader_id    BIGINT       NOT NULL REFERENCES readers (id),
    loan_item_id BIGINT       REFERENCES loan_items (id),
    amount       BIGINT       NOT NULL CHECK (amount >= 0),
    reason       VARCHAR(20)  NOT NULL
        CONSTRAINT ck_fines_reason CHECK (reason IN ('OVERDUE', 'DAMAGED', 'LOST')),
    status       VARCHAR(20)  NOT NULL DEFAULT 'UNPAID'
        CONSTRAINT ck_fines_status CHECK (status IN ('UNPAID', 'PAID')),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    paid_at      TIMESTAMPTZ,
    collected_by VARCHAR(100)
);

CREATE INDEX idx_fines_reader_status ON fines (reader_id, status);
CREATE INDEX idx_fines_loan_item ON fines (loan_item_id);

CREATE TABLE notifications (
    id                    BIGSERIAL PRIMARY KEY,
    recipient_keycloak_id VARCHAR(64)  NOT NULL,
    reader_id             BIGINT       REFERENCES readers (id),
    type                  VARCHAR(30)  NOT NULL
        CONSTRAINT ck_notifications_type CHECK (type IN ('DUE_SOON', 'OVERDUE', 'RESERVATION_READY', 'SYSTEM')),
    title                 VARCHAR(255) NOT NULL,
    message               TEXT         NOT NULL,
    read                  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_recipient ON notifications (recipient_keycloak_id, read, created_at DESC);
CREATE INDEX idx_notifications_reader ON notifications (reader_id);

CREATE TABLE audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    username    VARCHAR(100) NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    entity_type VARCHAR(50),
    entity_id   VARCHAR(64),
    detail      TEXT,
    ip_address  VARCHAR(64),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_username ON audit_logs (username);
CREATE INDEX idx_audit_logs_action ON audit_logs (action);
