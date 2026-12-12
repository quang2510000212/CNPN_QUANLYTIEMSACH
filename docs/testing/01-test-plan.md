# 01. Kế hoạch kiểm thử (Test Plan)

Ticket **KAN-139**, user story US-10.1. Cấu trúc theo IEEE 829 rút gọn. Hệ thống: Website hỗ trợ hệ thống phân quyền vai trò trong thư viện (LV23-038).

| Mục | Nội dung |
|---|---|
| Mã tài liệu | TP-01 |
| Phiên bản | 1.0 (2026-12-13) |
| Người lập | QA |
| Căn cứ | [SRS](../analysis/04-srs.md) (41 FR, 34 NFR), [use case](../analysis/05-use-case.md), [API contract](../api-contract.md), [ma trận quyền](../analysis/08-ma-tran-quyen.md) |

## 1. Giới thiệu và mục tiêu

Xác nhận hệ thống đáp ứng SRS, đặc biệt là cơ chế **phân quyền động theo vai trò** (ADMIN, LIBRARIAN, READER và vai trò Admin tự tạo), các quy tắc mượn – trả – phạt và độ chính xác của số liệu báo cáo. Kết quả kiểm thử được ghi ở [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md).

## 2. Phạm vi

### 2.1 Trong phạm vi

| Nhóm | Nội dung | File test case |
|---|---|---|
| Xác thực | Đăng nhập, đăng xuất, khóa tài khoản, đăng ký, quên mật khẩu, `/api/me` | [10](10-tc-dang-nhap.md) |
| Phân quyền | Ma trận quyền, vai trò, hiệu lực tức thì | [11](11-tc-ma-tran-quyen.md) |
| Người dùng | Tìm, tạo, sửa, khóa, gán vai trò, đặt lại mật khẩu | [12](12-tc-nguoi-dung.md) |
| Bảo mật API | 401/403 theo vai trò × endpoint | [13](13-tc-truy-cap-trai-phep.md) |
| Sách | Đầu sách, danh mục, ảnh bìa, bản sao, import/export | [14](14-tc-dau-sach.md) |
| Độc giả | Hồ sơ, thẻ, gia hạn, khóa, hồ sơ cá nhân | [15](15-tc-doc-gia.md) |
| Mượn trả | Quy tắc mượn, quy định mượn, đặt trước, gia hạn | [16](16-tc-quy-tac-muon.md) |
| Phạt | Tính phạt biên, thu phạt, biên nhận | [17](17-tc-tinh-phat.md) |
| Tra cứu | Tìm kiếm, lọc, phân trang, sắp xếp, gợi ý | [18](18-tc-tim-kiem.md) |
| Báo cáo | Dashboard, PDF/Excel, thông báo, job nhắc hạn | [19](19-tc-bao-cao.md) |

### 2.2 Ngoài phạm vi

- Triển khai production, HTTPS, reverse proxy (kiểm khi triển khai demo, ticket US-11.1).
- Kiểm thử tải lớn, kiểm thử xâm nhập chuyên sâu (chỉ kiểm 401/403, injection cơ bản qua tham số tìm kiếm).
- Cổng thanh toán (hệ thống chỉ ghi nhận tiền phạt thu tại quầy).
- Tương thích trình duyệt cũ; chỉ kiểm Chrome và Firefox bản mới (NFR-18 kiểm đại diện).

## 3. Chiến lược kiểm thử

| Tầng | Công cụ | Nội dung | Ai chạy, khi nào |
|---|---|---|---|
| Unit backend | JUnit 5, Mockito (Surefire, `*Test.java`) | Quy tắc nghiệp vụ trong service (tính phạt, điều kiện mượn, hàng đợi đặt trước, ma trận quyền); controller với MockMvc và `jwt()` kiểm 401/403/400/409 | Lập trình viên, mỗi lần commit; CI job `backend` chạy `mvn -B verify` |
| Integration backend | Spring Boot Test + Testcontainers PostgreSQL (Failsafe, `*IT.java`) | Flyway chạy đủ V1 đến V6, luồng mượn rồi trả trễ sinh phạt, dữ liệu mẫu, truy cập ẩn danh | Như trên (cần Docker) |
| Coverage | JaCoCo | Mục tiêu NFR-25: lớp service từ 70% | CI tóm tắt vào `GITHUB_STEP_SUMMARY` |
| Unit frontend | Vitest, React Testing Library, oxlint | Trang, route guard theo quyền, client API, tiện ích định dạng | `cd frontend && npx vitest --run`; CI job `frontend` |
| API tự động | Postman/Newman (`tests/postman`) | Luồng chính 6 nhóm: công khai, `/api/me`, độc giả, mượn trả, phạt, dashboard/nhật ký; chạy với backend thật + Keycloak thật | CI job `api-test` |
| Giao diện thủ công | Trình duyệt, Mailpit (:8025) | Các bước trong file 10 đến 19 đánh dấu "Thủ công": đăng nhập Keycloak, đăng ký, quên mật khẩu, ma trận quyền trên UI, mở PDF/Excel | QA, tuần 6 |
| Bảo mật | MockMvc `jwt()` + thủ công bằng Postman | Ma trận vai trò × endpoint mong đợi 200/401/403 (file 13); token hết hạn; ẩn menu theo quyền | QA + tự động |
| Hiệu năng tra cứu | Postman Runner hoặc `curl` lặp 30 lần | `GET /api/books` với từ khóa, bộ lọc, sắp xếp trên kho 10.000 đầu sách, đạt NFR-09 (dưới 1 giây, phân vị 95) | QA, tuần 6, sau khi sinh dữ liệu lớn |

Nguyên tắc: test case ở file 10 đến 19 có cột **Tự động hóa**; ô ghi "Thủ công" nghĩa là chưa có test tự động tương ứng. Test tự động hiện có thống kê ở [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md).

Kỹ thuật thiết kế: phân vùng tương đương, phân tích giá trị biên (trễ 0/1/n ngày, 366/367 ngày, 1/48/49 tháng, 2 MB), bảng quyết định (điều kiện mượn), kiểm thử âm (dữ liệu sai, thiếu quyền).

## 4. Môi trường kiểm thử

| Thành phần | Thiết lập |
|---|---|
| Hạ tầng | `docker compose -f infra/docker-compose.yml up -d`: PostgreSQL 16 (:5432), Keycloak 26 (:8080, import realm `thu-vien`), Mailpit (UI :8025, SMTP :1025) |
| Backend | `cd backend && mvn spring-boot:run` (:8081); Flyway V1 đến V6 nạp dữ liệu mẫu (30 đầu sách, 5 độc giả DG000001 đến DG000005, 4 lượt mượn đang mở, 1 khoản phạt chưa thu) |
| Frontend | `cd frontend && npm install && npm run dev` (http://localhost:5173) |
| Trình duyệt | Chrome và Firefox bản mới; kiểm responsive ở 375 px và 1440 px |
| Công cụ | Postman hoặc Newman, `curl`, Excel hoặc LibreOffice (mở xlsx), trình đọc PDF |

Tài khoản dev (realm `thu-vien`, chỉ dùng ở máy local):

| Tên đăng nhập | Mật khẩu | Vai trò | Ghi chú |
|---|---|---|---|
| `admin1` | `Admin@123` | ADMIN | 15 quyền |
| `thuthu1` | `Thuthu@123` | LIBRARIAN | 9 quyền |
| `docgia1` | `Docgia@123` | READER | 4 quyền; email `docgia1@thuvien.local` liên kết với độc giả DG000001 ở lần đăng nhập đầu |
| `admin` (Keycloak console) | `admin` | Quản trị Keycloak | http://localhost:8080 |

Dữ liệu mẫu dùng trong test case (từ `V3__sample_data.sql`): độc giả DG000001 Độc Giả Một (sinh viên), DG000002 Nguyễn Văn An, DG000003 Trần Thị Bình, DG000004 Lê Quang Cường (giảng viên, còn khoản phạt 30.000 đ chưa thu), DG000005 Phạm Thu Hà; bản sao BC000001 đến BC0000xx theo thứ tự đầu sách; BC000013 (Chí Phèo) đang mượn quá hạn 16 ngày bởi DG000002.

Hoàn nguyên dữ liệu: `docker compose -f infra/docker-compose.yml down -v` rồi `up -d` và khởi động lại backend để nạp lại dữ liệu mẫu trước mỗi vòng test thủ công.

## 5. Tiêu chí vào và ra

### 5.1 Tiêu chí vào (bắt đầu một vòng kiểm thử)

1. Nhánh `develop` build thành công; CI xanh ở các job `backend` và `frontend`.
2. Docker Compose khởi động đủ PostgreSQL, Keycloak, Mailpit; `GET /actuator/health` trả `UP`.
3. Dữ liệu mẫu nạp đúng (30 đầu sách, 5 độc giả) và 3 tài khoản dev đăng nhập được.
4. Test case của module đã được rà soát.

### 5.2 Tiêu chí ra (kết thúc kiểm thử)

1. 100% test case mức ưu tiên cao (nhóm Bảo mật, quy tắc mượn, tính phạt) đã chạy; tỷ lệ Pass tối thiểu 95% toàn bộ.
2. Không còn lỗi mở mức Nghiêm trọng (Blocker/Critical); lỗi Major còn lại có kế hoạch xử lý được nhóm chấp nhận.
3. Test tự động: backend `mvn verify` xanh, Newman xanh, Vitest xanh.
4. JaCoCo lớp service từ 70% (NFR-25).
5. Mọi UC01 đến UC28 có ít nhất một test case đã chạy ([02-test-case-tong-hop.md](02-test-case-tong-hop.md)).
6. Kết quả ghi đủ ở [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md).

Tiêu chí tạm dừng: Keycloak hoặc PostgreSQL không khởi động; lỗi chặn đăng nhập; hơn 30% test case của một vòng thất bại vì cùng một nguyên nhân.

## 6. Rủi ro và giải pháp

| Mã | Rủi ro | Mức | Giải pháp |
|---|---|---|---|
| R-01 | Backend chưa được build trên CI tại thời điểm viết tài liệu này (môi trường soạn tài liệu không có Docker daemon nên không chạy được integration test Testcontainers); chưa có kết quả `mvn verify` | Cao | Không ghi kết quả giả; cập nhật số liệu từ CI ở [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md) khi CI chạy; sửa lỗi build ưu tiên trước vòng test thủ công |
| R-02 | Integration test cần Docker (Testcontainers); phiên bản Docker mới yêu cầu API 1.44 | Trung bình | CI đã ghi `api.version=1.44` vào `~/.docker-java.properties`; máy dev cần Docker 24+ |
| R-03 | Test phụ thuộc thời gian (hạn trả, ngày trễ, job 07:00 và 00:05) | Trung bình | Service dùng `Clock` có thể giả lập; test thủ công dùng dữ liệu mẫu có ngày tương đối (`current_date - n`) hoặc chỉnh trực tiếp `due_date` trong DB |
| R-04 | Dữ liệu mẫu bị thay đổi sau mỗi vòng test thủ công (mượn, trả, thu phạt) làm sai kết quả mong đợi vòng sau | Trung bình | Hoàn nguyên bằng `down -v` trước mỗi vòng; ghi rõ "dữ liệu mẫu gốc" trong tiền điều kiện |
| R-05 | Email đặt lại mật khẩu, nhắc hạn phụ thuộc SMTP | Thấp | Dùng Mailpit ở :8025 |
| R-06 | Khóa tài khoản sau 5 lần sai (chờ 60 giây, tăng dần) làm gián đoạn test đăng nhập | Thấp | Dùng tài khoản riêng tạo cho test khóa, không dùng `admin1`; chờ hết thời gian hoặc mở khóa trong Keycloak |
| R-07 | Thiếu dữ liệu lớn cho kiểm hiệu năng NFR-09 | Trung bình | Sinh 10.000 đầu sách bằng script SQL `generate_series` trên DB test riêng |
| R-08 | Số test case thủ công lớn so với thời gian tuần 6 | Trung bình | Ưu tiên theo loại: Bảo mật và Biên trước; chia theo vai trò QA |
| R-09 | Quy tắc phân quyền động: đổi ma trận ở test này ảnh hưởng test khác | Trung bình | Test ma trận chạy cuối vòng, luôn khôi phục ma trận mặc định (xem file 11) |

## 7. Lịch kiểm thử theo tuần

Bám kế hoạch 8 tuần của dự án (xem [README](../../README.md)).

| Tuần | Hoạt động kiểm thử | Sản phẩm |
|---|---|---|
| 1 | Review SRS (KAN-64) | [00-review-srs.md](00-review-srs.md) |
| 2 | Lập test plan, mẫu test case | Tài liệu này |
| 3 | Viết test case đăng nhập, ma trận quyền, người dùng, truy cập trái phép, sách, độc giả; unit test song song với lập trình | File 10 đến 15 |
| 4 | Viết test case mượn trả, phạt, tìm kiếm | File 16 đến 18 |
| 5 | Viết test case báo cáo; Newman chạy trên CI; tổng hợp truy vết UC → TC | File 19, [02](02-test-case-tong-hop.md) |
| 6 | Chạy test thủ công vòng 1, ghi lỗi (Bug) lên Jira, sửa lỗi; kiểm hiệu năng tra cứu; đo coverage | [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md) cập nhật |
| 7 | Chạy lại (regression) sau sửa lỗi; kiểm môi trường demo trực tuyến | Kết quả vòng 2 |
| 8 | Chốt báo cáo kiểm thử cho hồ sơ nộp | Bản cuối |

## 8. Vai trò và trách nhiệm

| Vai trò | Trách nhiệm |
|---|---|
| QA (label Jira `role-tester-qa`) | Lập test plan, viết và chạy test case thủ công, ghi Bug, tổng hợp kết quả |
| Backend | Viết và duy trì unit/integration test backend; sửa Bug API; giữ CI backend xanh |
| Frontend | Viết Vitest; sửa Bug giao diện |
| Database/DevOps | Duy trì Docker Compose, CI (Newman, JaCoCo), dữ liệu mẫu |
| BA/PO | Xác nhận kết quả mong đợi khi SRS chưa rõ; nghiệm thu |
| Điều phối (phiên chính) | Review, merge, chuyển trạng thái Jira |

## 9. Sản phẩm bàn giao

Test plan (tài liệu này), review SRS, 10 file test case, bảng tổng hợp truy vết, báo cáo kết quả kiểm thử, mẫu ghi Bug. Mục lục: [README.md](README.md).

## 10. Quản lý lỗi

Lỗi ghi thành issue loại **Bug** trong Jira project `KAN`, mẫu ở [03-ket-qua-kiem-thu.md](03-ket-qua-kiem-thu.md) mục 5. Mức độ: Blocker (chặn chức năng chính hoặc hổng bảo mật), Critical (sai nghiệp vụ tiền, quyền), Major (sai chức năng có cách tránh), Minor (giao diện, thông báo).
