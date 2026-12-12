-- Dữ liệu mẫu cho môi trường phát triển/demo. Ngày giờ tính theo thời điểm chạy migration.

INSERT INTO categories (id, name, description) VALUES
    (1, 'Văn học', 'Tiểu thuyết, truyện ngắn, thơ'),
    (2, 'Khoa học - Công nghệ', 'Khoa học tự nhiên, vũ trụ, nhân loại học'),
    (3, 'Kinh tế', 'Kinh tế, tài chính, đầu tư'),
    (4, 'Lịch sử', 'Lịch sử và văn hóa'),
    (5, 'Thiếu nhi', 'Sách dành cho thiếu nhi'),
    (6, 'Kỹ năng sống', 'Phát triển bản thân, giao tiếp'),
    (7, 'Giáo trình đại học', 'Giáo trình các ngành đào tạo'),
    (8, 'Ngoại ngữ', 'Sách học ngoại ngữ');

INSERT INTO authors (id, name) VALUES
    (1, 'Nguyễn Nhật Ánh'),
    (2, 'Tô Hoài'),
    (3, 'Nam Cao'),
    (4, 'Nguyễn Du'),
    (5, 'Vũ Trọng Phụng'),
    (6, 'Dale Carnegie'),
    (7, 'Yuval Noah Harari'),
    (8, 'Nguyễn Hiến Lê'),
    (9, 'Trần Trọng Kim'),
    (10, 'Paulo Coelho'),
    (11, 'Stephen Hawking'),
    (12, 'Thomas H. Cormen'),
    (13, 'Robert T. Kiyosaki'),
    (14, 'N. Gregory Mankiw'),
    (15, 'Raymond Murphy');

INSERT INTO publishers (id, name) VALUES
    (1, 'NXB Trẻ'),
    (2, 'NXB Kim Đồng'),
    (3, 'NXB Văn học'),
    (4, 'NXB Giáo dục Việt Nam'),
    (5, 'NXB Tổng hợp TP.HCM');

INSERT INTO books (id, isbn, title, category_id, publisher_id, publish_year, description, price) VALUES
    (1, '9786041000001', 'Cho tôi xin một vé đi tuổi thơ', 1, 1, 2008, 'Sách Cho tôi xin một vé đi tuổi thơ - dữ liệu mẫu.', 80000),
    (2, '9786041000002', 'Mắt biếc', 1, 1, 2019, 'Sách Mắt biếc - dữ liệu mẫu.', 110000),
    (3, '9786041000003', 'Tôi thấy hoa vàng trên cỏ xanh', 1, 1, 2010, 'Sách Tôi thấy hoa vàng trên cỏ xanh - dữ liệu mẫu.', 125000),
    (4, '9786041000004', 'Kính vạn hoa', 5, 2, 2014, 'Sách Kính vạn hoa - dữ liệu mẫu.', 45000),
    (5, '9786041000005', 'Dế Mèn phiêu lưu ký', 5, 2, 2018, 'Sách Dế Mèn phiêu lưu ký - dữ liệu mẫu.', 60000),
    (6, '9786041000006', 'Chí Phèo', 1, 3, 2015, 'Sách Chí Phèo - dữ liệu mẫu.', 50000),
    (7, '9786041000007', 'Lão Hạc', 1, 3, 2016, 'Sách Lão Hạc - dữ liệu mẫu.', 45000),
    (8, '9786041000008', 'Truyện Kiều', 1, 3, 2017, 'Sách Truyện Kiều - dữ liệu mẫu.', 90000),
    (9, '9786041000009', 'Số đỏ', 1, 3, 2016, 'Sách Số đỏ - dữ liệu mẫu.', 70000),
    (10, '9786041000010', 'Đắc nhân tâm', 6, 5, 2018, 'Sách Đắc nhân tâm - dữ liệu mẫu.', 86000),
    (11, '9786041000011', 'Quẳng gánh lo đi và vui sống', 6, 5, 2017, 'Sách Quẳng gánh lo đi và vui sống - dữ liệu mẫu.', 78000),
    (12, '9786041000012', 'Sapiens: Lược sử loài người', 2, 5, 2017, 'Sách Sapiens: Lược sử loài người - dữ liệu mẫu.', 189000),
    (13, '9786041000013', 'Homo Deus: Lược sử tương lai', 2, 5, 2018, 'Sách Homo Deus: Lược sử tương lai - dữ liệu mẫu.', 199000),
    (14, '9786041000014', 'Nhà giả kim', 1, 3, 2013, 'Sách Nhà giả kim - dữ liệu mẫu.', 69000),
    (15, '9786041000015', 'Lược sử thời gian', 2, 1, 2018, 'Sách Lược sử thời gian - dữ liệu mẫu.', 120000),
    (16, '9786041000016', 'Vũ trụ trong vỏ hạt dẻ', 2, 1, 2019, 'Sách Vũ trụ trong vỏ hạt dẻ - dữ liệu mẫu.', 135000),
    (17, '9786041000017', 'Nhập môn giải thuật', 7, 4, 2019, 'Sách Nhập môn giải thuật - dữ liệu mẫu.', 350000),
    (18, '9786041000018', 'Tôi tự học', 6, 5, 2016, 'Sách Tôi tự học - dữ liệu mẫu.', 65000),
    (19, '9786041000019', 'Luyện văn', 6, 5, 2015, 'Sách Luyện văn - dữ liệu mẫu.', 60000),
    (20, '9786041000020', 'Việt Nam sử lược', 4, 3, 2015, 'Sách Việt Nam sử lược - dữ liệu mẫu.', 120000),
    (21, '9786041000021', 'Nho giáo', 4, 3, 2016, 'Sách Nho giáo - dữ liệu mẫu.', 150000),
    (22, '9786041000022', 'Truyện Tây Bắc', 1, 3, 2015, 'Sách Truyện Tây Bắc - dữ liệu mẫu.', 55000),
    (23, '9786041000023', 'Tuyển tập truyện ngắn Việt Nam', 1, 3, 2014, 'Sách Tuyển tập truyện ngắn Việt Nam - dữ liệu mẫu.', 95000),
    (24, '9786041000024', 'Cha giàu cha nghèo', 3, 5, 2017, 'Sách Cha giàu cha nghèo - dữ liệu mẫu.', 98000),
    (25, '9786041000025', 'Nguyên lý kinh tế học', 3, 4, 2019, 'Sách Nguyên lý kinh tế học - dữ liệu mẫu.', 280000),
    (26, '9786041000026', 'Đời thừa', 1, 3, 2015, 'Sách Đời thừa - dữ liệu mẫu.', 48000),
    (27, '9786041000027', 'Cô gái đến từ hôm qua', 1, 1, 2011, 'Sách Cô gái đến từ hôm qua - dữ liệu mẫu.', 75000),
    (28, '9786041000028', 'Ngồi khóc trên cây', 1, 1, 2013, 'Sách Ngồi khóc trên cây - dữ liệu mẫu.', 85000),
    (29, '9786041000029', 'Bồ câu không đưa thư', 1, 1, 2012, 'Sách Bồ câu không đưa thư - dữ liệu mẫu.', 70000),
    (30, '9786041000030', 'English Grammar in Use', 8, 4, 2019, 'Sách English Grammar in Use - dữ liệu mẫu.', 150000);

INSERT INTO book_authors (book_id, author_id) VALUES
    (1, 1),
    (2, 1),
    (3, 1),
    (4, 1),
    (5, 2),
    (6, 3),
    (7, 3),
    (8, 4),
    (9, 5),
    (10, 6),
    (11, 6),
    (12, 7),
    (13, 7),
    (14, 10),
    (15, 11),
    (16, 11),
    (17, 12),
    (18, 8),
    (19, 8),
    (20, 9),
    (21, 9),
    (22, 2),
    (23, 2),
    (23, 3),
    (23, 5),
    (24, 13),
    (25, 14),
    (26, 3),
    (27, 1),
    (28, 1),
    (29, 1),
    (30, 15);

INSERT INTO book_copies (barcode, book_id, shelf_location, status)
SELECT 'BC' || lpad((row_number() OVER (ORDER BY b.id, g.n))::text, 6, '0'),
       b.id,
       'Kệ ' || chr(64 + b.category_id::int) || '-0' || (1 + b.id % 3),
       'AVAILABLE'
FROM books b
CROSS JOIN LATERAL generate_series(1, 1 + (b.id % 4)::int) AS g(n);

-- keycloak_user_id để NULL: được liên kết khi người dùng đăng nhập lần đầu (theo email)
INSERT INTO readers (id, card_number, full_name, email, phone, type, card_expiry, status) VALUES
    (1, 'DG000001', 'Độc Giả Một', 'docgia1@thuvien.local', '0901000001', 'STUDENT', current_date + 365, 'ACTIVE'),
    (2, 'DG000002', 'Nguyễn Văn An', 'an.nguyen@thuvien.local', '0901000002', 'STUDENT', current_date + 365, 'ACTIVE'),
    (3, 'DG000003', 'Trần Thị Bình', 'binh.tran@thuvien.local', '0901000003', 'STUDENT', current_date + 365, 'ACTIVE'),
    (4, 'DG000004', 'Lê Quang Cường', 'cuong.le@thuvien.local', '0901000004', 'LECTURER', current_date + 365, 'ACTIVE'),
    (5, 'DG000005', 'Phạm Thu Hà', 'ha.pham@thuvien.local', '0901000005', 'STUDENT', current_date + 365, 'ACTIVE');

SELECT setval('reader_card_seq', 5);

INSERT INTO loans (id, reader_id, created_at, created_by) VALUES
    (1, 1, now() - interval '5 days', 'thuthu1'),
    (2, 2, now() - interval '30 days', 'thuthu1'),
    (3, 3, now() - interval '20 days', 'thuthu1'),
    (4, 4, now() - interval '40 days', 'thuthu1'),
    (5, 5, now() - interval '3 days', 'thuthu1');

INSERT INTO loan_items (id, loan_id, copy_id, due_date, returned_at, condition, renew_count) VALUES
    (1, 1, (SELECT id FROM book_copies WHERE barcode = 'BC000023'), current_date + 9, NULL, NULL, 0),
    (2, 1, (SELECT id FROM book_copies WHERE barcode = 'BC000030'), current_date + 9, NULL, NULL, 0),
    (3, 2, (SELECT id FROM book_copies WHERE barcode = 'BC000013'), current_date - 16, NULL, NULL, 0),
    (4, 3, (SELECT id FROM book_copies WHERE barcode = 'BC000003'), current_date - 6, now() - interval '8 days', 'GOOD', 0),
    (5, 4, (SELECT id FROM book_copies WHERE barcode = 'BC000020'), current_date - 26, now() - interval '20 days', 'GOOD', 0),
    (6, 5, (SELECT id FROM book_copies WHERE barcode = 'BC000041'), current_date + 11, NULL, NULL, 0);

UPDATE book_copies SET status = 'BORROWED' WHERE barcode IN ('BC000023', 'BC000030', 'BC000013', 'BC000041');

-- Khoản phạt trả trễ 6 ngày x 5.000đ, chưa thu
INSERT INTO fines (id, reader_id, loan_item_id, amount, reason, status, created_at) VALUES
    (1, 4, 5, 30000, 'OVERDUE', 'UNPAID', now() - interval '20 days');

SELECT setval('categories_id_seq', (SELECT max(id) FROM categories));
SELECT setval('authors_id_seq', (SELECT max(id) FROM authors));
SELECT setval('publishers_id_seq', (SELECT max(id) FROM publishers));
SELECT setval('books_id_seq', (SELECT max(id) FROM books));
SELECT setval('readers_id_seq', (SELECT max(id) FROM readers));
SELECT setval('loans_id_seq', (SELECT max(id) FROM loans));
SELECT setval('loan_items_id_seq', (SELECT max(id) FROM loan_items));
SELECT setval('fines_id_seq', (SELECT max(id) FROM fines));
