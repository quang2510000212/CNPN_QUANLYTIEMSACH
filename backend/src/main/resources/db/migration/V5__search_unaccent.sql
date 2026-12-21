-- Tra cứu sách không dấu: extension unaccent + hàm bọc IMMUTABLE (unaccent gốc chỉ STABLE nên không dùng được trong index).
CREATE EXTENSION IF NOT EXISTS unaccent;

CREATE OR REPLACE FUNCTION f_unaccent(text)
    RETURNS text
    LANGUAGE sql
    IMMUTABLE
    PARALLEL SAFE
    STRICT
AS $$ SELECT public.unaccent('public.unaccent', $1) $$;

-- Khớp đúng biểu thức mà BookSpecifications dùng: lower(f_unaccent(title))
CREATE INDEX idx_books_title_unaccent ON books (lower(f_unaccent(title)));
