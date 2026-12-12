# 02. Tổng hợp test case và truy vết use case

Ticket **KAN-140**, user story US-10.1. Tổng hợp từ 10 file test case (KAN-80 đến KAN-133) và truy vết ngược về use case ([05-use-case.md](../analysis/05-use-case.md)) và yêu cầu ([04-srs.md](../analysis/04-srs.md)). Số liệu dưới đây được đếm trực tiếp từ các bảng test case (dòng bắt đầu bằng `TC-`) tại thời điểm viết.

## 1. Danh sách file test case

| File | Module | Ticket | Tiền tố mã | Số TC |
|---|---|---|---|---:|
| [10-tc-dang-nhap.md](10-tc-dang-nhap.md) | Đăng nhập, đăng ký, quên mật khẩu | KAN-80 | `TC-AUTH-nn` | 21 |
| [11-tc-ma-tran-quyen.md](11-tc-ma-tran-quyen.md) | Ma trận phân quyền, vai trò, nhật ký | KAN-88 | `TC-RBAC-nn` | 23 |
| [12-tc-nguoi-dung.md](12-tc-nguoi-dung.md) | Quản lý người dùng | KAN-91 | `TC-USER-nn` | 22 |
| [13-tc-truy-cap-trai-phep.md](13-tc-truy-cap-trai-phep.md) | Truy cập trái phép 401/403 | KAN-94 | `TC-SEC-nn` | 24 |
| [14-tc-dau-sach.md](14-tc-dau-sach.md) | Đầu sách, danh mục, bản sao, import/export | KAN-99 | `TC-BOOK-nn` | 31 |
| [15-tc-doc-gia.md](15-tc-doc-gia.md) | Độc giả và hồ sơ cá nhân | KAN-106 | `TC-READER-nn` | 20 |
| [16-tc-quy-tac-muon.md](16-tc-quy-tac-muon.md) | Quy tắc mượn, quy định, đặt trước, gia hạn | KAN-112 | `TC-LOAN-nn` | 40 |
| [17-tc-tinh-phat.md](17-tc-tinh-phat.md) | Tính phạt, thu phạt, biên nhận | KAN-115 | `TC-FINE-nn` | 28 |
| [18-tc-tim-kiem.md](18-tc-tim-kiem.md) | Tìm kiếm, lọc, gợi ý | KAN-124 | `TC-SEARCH-nn` | 24 |
| [19-tc-bao-cao.md](19-tc-bao-cao.md) | Báo cáo, dashboard, thông báo, nhắc hạn | KAN-133 | `TC-RPT-nn` | 25 |
| **Tổng** | | | | **258** |

## 2. Thống kê theo module và loại

Mỗi test case có một hoặc nhiều nhãn loại (ví dụ "Âm, Bảo mật"), vì vậy tổng số nhãn lớn hơn tổng số test case. Cột "Tự động" là số test case có test tự động đối ứng (tên lớp hoặc phương thức JUnit, Vitest hoặc yêu cầu Postman ghi ở cột Tự động hóa); cột "Chỉ thủ công" là phần còn lại; test đối ứng có thể chỉ bao phủ một phần các bước (phần còn lại ghi "Thủ công" ở cột Tự động hóa).

| Module | Số TC | Chức năng | Bảo mật | Biên | Âm | Tự động | Chỉ thủ công |
|---|---:|---:|---:|---:|---:|---:|---:|
| Đăng nhập, đăng ký, quên mật khẩu | 21 | 10 | 9 | 4 | 8 | 10 | 11 |
| Ma trận phân quyền, vai trò, nhật ký | 23 | 13 | 8 | 3 | 8 | 23 | 0 |
| Quản lý người dùng | 22 | 10 | 3 | 6 | 9 | 15 | 7 |
| Truy cập trái phép 401/403 | 24 | 2 | 21 | 1 | 7 | 19 | 5 |
| Đầu sách, danh mục, bản sao, import/export | 31 | 15 | 3 | 5 | 15 | 30 | 1 |
| Độc giả và hồ sơ cá nhân | 20 | 13 | 1 | 4 | 9 | 20 | 0 |
| Quy tắc mượn, quy định, đặt trước, gia hạn | 40 | 14 | 5 | 8 | 18 | 39 | 1 |
| Tính phạt, thu phạt, biên nhận | 28 | 10 | 2 | 13 | 5 | 26 | 2 |
| Tìm kiếm, lọc, gợi ý | 24 | 16 | 2 | 6 | 4 | 22 | 2 |
| Báo cáo, dashboard, thông báo, nhắc hạn | 25 | 14 | 3 | 8 | 5 | 25 | 0 |
| **Tổng** | **258** | **117** | **57** | **58** | **88** | **229** | **29** |

Các test case "Chỉ thủ công" cần QA chạy ở vòng kiểm thử tuần 6 (xem [01-test-plan.md](01-test-plan.md)). Test case có test tự động đối ứng vẫn cần ít nhất một lần chạy thủ công ở giao diện nếu cột Các bước mô tả thao tác giao diện.

## 3. Truy vết use case → test case

| UC | Tên use case | Quyền | Số TC | Test case |
|---|---|---|---:|---|
| UC01 | Đăng nhập / đăng xuất | — | 5 | TC-AUTH-01, TC-AUTH-02, TC-AUTH-03, TC-AUTH-04, TC-AUTH-11 |
| UC02 | Đăng ký tài khoản, quên mật khẩu | — | 4 | TC-AUTH-15, TC-AUTH-16, TC-AUTH-17, TC-AUTH-18 |
| UC03 | Xem thông tin và quyền của tôi | — | 2 | TC-AUTH-13, TC-AUTH-14 |
| UC04 | Quản lý vai trò | `ROLE_MANAGE` | 6 | TC-RBAC-12, TC-RBAC-13, TC-RBAC-14, TC-RBAC-15, TC-RBAC-16, TC-RBAC-17 |
| UC05 | Quản lý ma trận quyền | `ROLE_MANAGE` | 7 | TC-RBAC-01, TC-RBAC-02, TC-RBAC-03, TC-RBAC-05, TC-RBAC-06, TC-RBAC-07, TC-RBAC-10 |
| UC06 | Cấu hình quy định mượn | `ROLE_MANAGE` | 3 | TC-LOAN-17, TC-LOAN-18, TC-LOAN-19 |
| UC07 | Quản lý người dùng | `USER_MANAGE` | 13 | TC-USER-01, TC-USER-02, TC-USER-03, TC-USER-05, TC-USER-06, TC-USER-07, TC-USER-09, TC-USER-10, TC-USER-12, TC-USER-13, TC-USER-14, TC-USER-16, TC-USER-18 |
| UC08 | Xem nhật ký hoạt động | `AUDIT_VIEW` | 5 | TC-RBAC-21, TC-RBAC-22, TC-RBAC-23, TC-USER-21, TC-FINE-28 |
| UC09 | Tra cứu sách | công khai | 13 | TC-SEARCH-01, TC-SEARCH-02, TC-SEARCH-03, TC-SEARCH-04, TC-SEARCH-05, TC-SEARCH-06, TC-SEARCH-08, TC-SEARCH-09, TC-SEARCH-10, TC-SEARCH-11, TC-SEARCH-12, TC-SEARCH-15, TC-SEARCH-22 |
| UC10 | Xem chi tiết và sách tương tự | công khai | 3 | TC-SEARCH-17, TC-SEARCH-18, TC-SEARCH-22 |
| UC11 | Xem sách gợi ý | đăng nhập | 2 | TC-SEARCH-19, TC-SEARCH-20 |
| UC12 | Quản lý thể loại, tác giả, NXB | `BOOK_MANAGE` | 3 | TC-BOOK-14, TC-BOOK-15, TC-BOOK-16 |
| UC13 | Quản lý đầu sách | `BOOK_MANAGE` | 8 | TC-BOOK-01, TC-BOOK-02, TC-BOOK-03, TC-BOOK-06, TC-BOOK-07, TC-BOOK-08, TC-BOOK-09, TC-BOOK-10 |
| UC14 | Quản lý bản sao | `BOOK_MANAGE` | 6 | TC-BOOK-17, TC-BOOK-18, TC-BOOK-19, TC-BOOK-20, TC-BOOK-21, TC-BOOK-22 |
| UC15 | Import sách từ Excel | `BOOK_IMPORT` | 5 | TC-BOOK-24, TC-BOOK-25, TC-BOOK-26, TC-BOOK-27, TC-BOOK-28 |
| UC16 | Export sách ra Excel | `BOOK_IMPORT` | 1 | TC-BOOK-30 |
| UC17 | Quản lý hồ sơ độc giả và thẻ | `READER_VIEW`, `READER_MANAGE` | 13 | TC-READER-01, TC-READER-02, TC-READER-03, TC-READER-05, TC-READER-06, TC-READER-07, TC-READER-08, TC-READER-09, TC-READER-10, TC-READER-11, TC-READER-12, TC-READER-13, TC-READER-15 |
| UC18 | Cập nhật hồ sơ cá nhân | đăng nhập | 3 | TC-READER-16, TC-READER-17, TC-READER-18 |
| UC19 | Lập phiếu mượn | `LOAN_CREATE` | 12 | TC-LOAN-01, TC-LOAN-03, TC-LOAN-05, TC-LOAN-06, TC-LOAN-07, TC-LOAN-08, TC-LOAN-09, TC-LOAN-10, TC-LOAN-11, TC-LOAN-12, TC-LOAN-15, TC-LOAN-26 |
| UC20 | Trả sách và tính phạt | `LOAN_RETURN` | 15 | TC-LOAN-25, TC-FINE-01, TC-FINE-02, TC-FINE-03, TC-FINE-04, TC-FINE-05, TC-FINE-06, TC-FINE-08, TC-FINE-09, TC-FINE-11, TC-FINE-12, TC-FINE-13, TC-FINE-14, TC-FINE-16, TC-FINE-18 |
| UC21 | Đặt trước sách | `RESERVATION_OWN` | 7 | TC-LOAN-21, TC-LOAN-22, TC-LOAN-23, TC-LOAN-25, TC-LOAN-27, TC-LOAN-28, TC-LOAN-30 |
| UC22 | Gia hạn sách | `LOAN_RENEW_OWN` | 6 | TC-LOAN-33, TC-LOAN-34, TC-LOAN-35, TC-LOAN-36, TC-LOAN-37, TC-LOAN-40 |
| UC23 | Xem sách đang mượn, lịch sử và phạt | `LOAN_VIEW_OWN` | 3 | TC-LOAN-32, TC-LOAN-40, TC-FINE-27 |
| UC24 | Thu tiền phạt, in biên nhận | `FINE_MANAGE` | 5 | TC-FINE-20, TC-FINE-21, TC-FINE-22, TC-FINE-24, TC-FINE-25 |
| UC25 | Xem dashboard | `REPORT_VIEW` | 4 | TC-RPT-01, TC-RPT-02, TC-RPT-03, TC-RPT-05 |
| UC26 | Xuất báo cáo PDF/Excel | `REPORT_VIEW` | 9 | TC-RPT-07, TC-RPT-08, TC-RPT-09, TC-RPT-10, TC-RPT-11, TC-RPT-12, TC-RPT-13, TC-RPT-14, TC-RPT-17 |
| UC27 | Xem và đọc thông báo | — | 2 | TC-RPT-19, TC-RPT-20 |
| UC28 | Nhắc hạn trả sách tự động | — | 2 | TC-RPT-23, TC-RPT-24 |

Kết quả: **28/28** use case có ít nhất một test case.

## 4. Truy vết yêu cầu chức năng → test case

| FR | Số TC | FR | Số TC | FR | Số TC | FR | Số TC |
|---|---:|---|---:|---|---:|---|---:|
| FR-01 | 9 | FR-02 | 5 | FR-03 | 6 | FR-04 | 27 |
| FR-05 | 5 | FR-06 | 8 | FR-07 | 13 | FR-08 | 11 |
| FR-09 | 9 | FR-10 | 5 | FR-11 | 4 | FR-12 | 10 |
| FR-13 | 4 | FR-14 | 7 | FR-15 | 18 | FR-16 | 3 |
| FR-17 | 3 | FR-18 | 7 | FR-19 | 2 | FR-20 | 6 |
| FR-21 | 9 | FR-22 | 1 | FR-23 | 5 | FR-24 | 5 |
| FR-25 | 9 | FR-26 | 12 | FR-27 | 1 | FR-28 | 3 |
| FR-29 | 18 | FR-30 | 9 | FR-31 | 6 | FR-32 | 6 |
| FR-33 | 8 | FR-34 | 2 | FR-35 | 3 | FR-36 | 2 |
| FR-37 | 7 | FR-38 | 11 | FR-39 | 1 | FR-40 | 5 |
| FR-41 | 3 |  |  |  |  |  |  |

Kết quả: **41/41** yêu cầu chức năng có ít nhất một test case.

Danh sách đầy đủ mã TC theo FR tra bằng cột "FR/UC" của từng file.

## 5. Yêu cầu phi chức năng

Có test case trực tiếp: NFR-01, NFR-02, NFR-03, NFR-04, NFR-05, NFR-06, NFR-07, NFR-08, NFR-09, NFR-10, NFR-11, NFR-12, NFR-13, NFR-14, NFR-15, NFR-19, NFR-22, NFR-33 (18/34).

Chưa có test case riêng (kiểm bằng cách khác):

| NFR | Cách kiểm |
|---|---|
| NFR-16 | kiểm thủ công thao tác quét mã vạch liên tiếp ở `/muon-tra/muon`, `/muon-tra/tra` (đo thời gian thao tác) ở vòng test giao diện |
| NFR-17 | mở `/swagger-ui.html` (có trong tiêu chí smoke test) |
| NFR-18 | kiểm đại diện Chrome, Firefox (01-test-plan mục 2.2) |
| NFR-20 | Docker Compose chạy trên Linux ở CI |
| NFR-21 | `ThuVienApplicationIT.contextStartsAndFlywayAppliedAllMigrations` |
| NFR-23 | kiểm khi triển khai (`pg_dump`), ngoài phạm vi test case |
| NFR-24 | review mã |
| NFR-25 | JaCoCo trên CI |
| NFR-26 | toàn bộ `*IT.java` và `*ControllerTest.java` |
| NFR-27 | Vitest, oxlint trên CI |
| NFR-28 | Newman trên CI |
| NFR-29 | workflow `ci.yml` |
| NFR-30 | review lịch sử commit |
| NFR-31 | `docker compose up -d` ở bước chuẩn bị môi trường |
| NFR-32 | kiểm khi triển khai production |
| NFR-34 | ba tài khoản dev ở môi trường test |

## 6. Ưu tiên chạy

1. Nhóm Bảo mật và Biên của module phân quyền, mượn, phạt (file 11, 13, 16, 17).
2. Nhóm Chức năng của luồng chính: đăng nhập, lập phiếu, trả sách, thu phạt, tìm kiếm, dashboard.
3. Nhóm Âm còn lại và giao diện.

