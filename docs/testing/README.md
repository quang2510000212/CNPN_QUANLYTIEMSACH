# Tài liệu kiểm thử

Đề tài **LV23-038 – Website hỗ trợ hệ thống phân quyền vai trò trong thư viện**. Tài liệu kiểm thử bám theo hệ thống đã cài đặt, [SRS](../analysis/04-srs.md) và [API contract](../api-contract.md). Tài liệu tiếng Việt, bảng Markdown, mỗi test case có mã `TC-<MODULE>-nn`.

| Tài liệu | Nội dung | Ticket |
|---|---|---|
| [00-review-srs.md](00-review-srs.md) | Checklist review SRS, bảng góp ý (3 điểm đã sửa trong SRS) | KAN-64 |
| [01-test-plan.md](01-test-plan.md) | Kế hoạch kiểm thử: phạm vi, chiến lược, môi trường, tiêu chí vào/ra, rủi ro, lịch, vai trò | KAN-139 |
| [02-test-case-tong-hop.md](02-test-case-tong-hop.md) | Thống kê test case theo module và loại, truy vết UC01 đến UC28 và FR-01 đến FR-41 → TC | KAN-140 |
| [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md) | Số lượng test tự động, kết quả chạy Vitest, trạng thái backend, mẫu ghi kết quả và mẫu báo lỗi Jira | KAN-157 |
| [10-tc-dang-nhap.md](10-tc-dang-nhap.md) | Đăng nhập, đăng xuất, khóa tài khoản, đăng ký, quên mật khẩu, `/api/me` | KAN-80 |
| [11-tc-ma-tran-quyen.md](11-tc-ma-tran-quyen.md) | Ma trận quyền, vai trò, hiệu lực tức thì, nhật ký `PERMISSION_CHANGE` | KAN-88 |
| [12-tc-nguoi-dung.md](12-tc-nguoi-dung.md) | Quản lý người dùng qua Keycloak Admin API | KAN-91 |
| [13-tc-truy-cap-trai-phep.md](13-tc-truy-cap-trai-phep.md) | Ma trận vai trò × endpoint (200/401/403), bảo mật dữ liệu cá nhân | KAN-94 |
| [14-tc-dau-sach.md](14-tc-dau-sach.md) | Đầu sách, danh mục, ảnh bìa, bản sao, import/export Excel | KAN-99 |
| [15-tc-doc-gia.md](15-tc-doc-gia.md) | Độc giả, thẻ, gia hạn thẻ, hồ sơ cá nhân | KAN-106 |
| [16-tc-quy-tac-muon.md](16-tc-quy-tac-muon.md) | Quy tắc mượn, quy định mượn, đặt trước, gia hạn | KAN-112 |
| [17-tc-tinh-phat.md](17-tc-tinh-phat.md) | Tính phạt giá trị biên, thu phạt, biên nhận PDF | KAN-115 |
| [18-tc-tim-kiem.md](18-tc-tim-kiem.md) | Tìm kiếm, lọc, phân trang, sắp xếp, gợi ý, hiệu năng | KAN-124 |
| [19-tc-bao-cao.md](19-tc-bao-cao.md) | Dashboard, báo cáo PDF/Excel, thông báo, job nhắc hạn | KAN-133 |

## Cách dùng

1. Dựng môi trường theo [01-test-plan.md](01-test-plan.md) mục 4 (`docker compose -f infra/docker-compose.yml up -d`, backend, frontend).
2. Chạy test tự động: `cd backend && mvn -B verify`; `cd frontend && npm ci && npx vitest --run`; Newman trong `tests/postman` (CI chạy sẵn, xem `.github/workflows/ci.yml`).
3. Chạy test case thủ công theo từng file 10 đến 19, đánh dấu cột Kết quả (Pass hoặc Fail); ghi vào bảng ở [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md) mục 4 và tạo Bug Jira theo mẫu ở mục 5 khi có lỗi.
4. Sau mỗi vòng, hoàn nguyên dữ liệu mẫu (`down -v` rồi `up -d`) trước vòng kế tiếp.

Tài khoản dev: `admin1 / Admin@123` (ADMIN), `thuthu1 / Thuthu@123` (LIBRARIAN), `docgia1 / Docgia@123` (READER). Chỉ dùng ở máy local.
