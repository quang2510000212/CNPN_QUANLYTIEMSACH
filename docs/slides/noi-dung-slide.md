# Nội dung slide bảo vệ – LV23-038

Ticket **KAN-158**. Bản nháp nội dung 18 slide (thời lượng đề xuất 15–20 phút gồm demo 5 phút). Số liệu lấy từ mã nguồn và tài liệu trong repo tại ngày 2026-12-21. Sơ đồ Mermaid dùng lại các sơ đồ đã có (xuất ảnh bằng GitHub, mermaid.live hoặc Marp). Chỗ `[...]` do nhóm tự điền.

Số liệu dùng trong slide (đã đo/đếm thật):

| Số liệu | Giá trị | Nguồn |
|---|---|---|
| Yêu cầu chức năng / phi chức năng | 41 FR / 34 NFR | `docs/analysis/04-srs.md` |
| Use case | 28 (đặc tả chi tiết 12) | `docs/analysis/05, 06` |
| Quyền × vai trò | 15 quyền × 3 vai trò | `docs/analysis/08-ma-tran-quyen.md` |
| Endpoint REST | khoảng 73 (đếm dòng bảng trong contract) | `docs/api-contract.md` |
| Migration Flyway | 6 (V1 đến V6) | `backend/src/main/resources/db/migration` |
| Test case thủ công | 258 (chưa chạy) | `docs/testing/02-test-case-tong-hop.md` |
| Test backend | 57 lớp, 395 `@Test` (chưa chạy trên CI) | `docs/testing/03-ket-qua-kiem-thu.md` |
| Test frontend | 26 tệp, 283 test, 283 đạt | chạy `npx vitest --run` ngày 2026-12-21 |
| Coverage frontend (`src/auth`, `api`, `utils`, `hooks`) | Statements 99,74%; Branches 96,35%; Functions 97,8%; Lines 100% | `npm run test:coverage` |

---

## Slide 1. Bìa

- Website hỗ trợ hệ thống phân quyền vai trò trong thư viện
- Mã đề tài: **LV23-038**
- Nhóm 5 sinh viên: [Tên SV 1], [Tên SV 2], [Tên SV 3], [Tên SV 4], [Tên SV 5]
- GVHD: [Tên GV]

**Gợi ý hình:** logo trường, ảnh chụp trang chủ hệ thống.

**Ghi chú thuyết trình:** Chào hội đồng, giới thiệu nhóm và đề tài. Nhấn mạnh trọng tâm là phân quyền vai trò động chứ không chỉ quản lý sách.

## Slide 2. Bối cảnh và vấn đề

- Thư viện trường vẫn ghi sổ hoặc dùng bảng tính
- Khó tra cứu, khó theo dõi sách quá hạn
- Tính phạt thủ công, dễ sai
- Mọi nhân viên dùng chung quyền, thiếu kiểm soát

**Gợi ý hình:** ảnh minh họa sổ mượn trả hoặc tóm tắt từ `docs/analysis/01-khao-sat.md`.

**Ghi chú thuyết trình:** Nêu các khó khăn thực tế của nghiệp vụ mượn trả. Dẫn sang vấn đề cốt lõi: ai được làm gì cần kiểm soát chặt và thay đổi được khi tổ chức thay đổi.

## Slide 3. Mục tiêu và phạm vi

- Số hóa nghiệp vụ thư viện trường
- Phân quyền động theo vai trò, Admin chỉnh trên giao diện
- Trong phạm vi: sách, độc giả, mượn trả, phạt, báo cáo
- Ngoài phạm vi: thanh toán trực tuyến, mượn sách điện tử

**Gợi ý hình:** bảng trong/ngoài phạm vi từ `docs/analysis/02-actor-pham-vi.md`.

**Ghi chú thuyết trình:** Phạm vi 8 tuần, nhóm 5 người nên có chọn lọc. Thu tiền phạt chỉ ghi nhận tiền mặt tại quầy. Chi tiết xem tài liệu phạm vi.

## Slide 4. Actor và use case

- 4 actor: Khách, Độc giả, Thủ thư, Admin
- Actor hệ thống: Keycloak, SMTP, bộ lập lịch
- 28 use case chia thành 5 module
- 41 yêu cầu chức năng, 34 phi chức năng

**Gợi ý hình:** sơ đồ use case tổng quát (`docs/analysis/05-use-case.md` mục 2).

**Ghi chú thuyết trình:** Mỗi actor có một tập chức năng riêng. Khách chỉ tra cứu; độc giả đặt trước, gia hạn; thủ thư làm nghiệp vụ quầy; Admin quản trị người dùng và quyền.

## Slide 5. Kiến trúc hệ thống

- Frontend: ReactJS (Vite, Ant Design)
- Backend: Spring Boot 3, Java 21
- CSDL: PostgreSQL 16 + Flyway
- Định danh: Keycloak 26, OIDC
- Giao tiếp REST, JSON, Bearer JWT

**Gợi ý hình:** sơ đồ kiến trúc tổng thể (`docs/analysis/07-kien-truc.md` mục 1).

**Ghi chú thuyết trình:** Keycloak lo xác thực, backend lo nghiệp vụ và kiểm tra quyền. Backend chia module theo lớp web, service, repository, entity; không trả entity thẳng ra API.

## Slide 6. Phân quyền vai trò động (RBAC)

- Vai trò là realm role trong Keycloak
- Quyền chi tiết lưu ở bảng `role_permissions`
- Backend kiểm tra bằng `@PreAuthorize`
- Frontend ẩn menu, nút theo danh sách quyền
- Admin sửa ma trận quyền không cần sửa mã

**Gợi ý hình:** ma trận 15 quyền × 3 vai trò (`docs/analysis/08-ma-tran-quyen.md` mục 1) và ảnh chụp màn hình quản lý vai trò.

**Ghi chú thuyết trình:** Đây là điểm khác biệt của đề tài. Token chỉ mang vai trò; quyền được tra từ DB nên thay đổi có hiệu lực mà không cần phát hành lại. Ẩn nút ở frontend chỉ để tiện dùng, bảo vệ thật nằm ở backend.

## Slide 7. Luồng đăng nhập OIDC PKCE

- Authorization Code + PKCE (S256)
- Mật khẩu chỉ nhập trên Keycloak
- SPA nhận token, tự làm mới
- API kiểm tra chữ ký qua JWKS và issuer

**Gợi ý hình:** sơ đồ tuần tự (`docs/analysis/07-kien-truc.md` mục 4 và mục 5).

**Ghi chú thuyết trình:** SPA là client công khai nên dùng PKCE thay vì client secret. Backend là Resource Server, không giữ phiên. Thiếu token trả 401, thiếu quyền trả 403.

## Slide 8. Cơ sở dữ liệu

- PostgreSQL 16, quản lý schema bằng Flyway
- 6 migration (V1 đến V6) kèm dữ liệu mẫu
- Đầu sách tách khỏi bản sao có mã vạch
- Bảng mượn, trả, phạt, đặt trước, thông báo, nhật ký

**Gợi ý hình:** ERD Mermaid trong `docs/erd.md`; mô tả bảng ở `docs/data-dictionary.md`.

**Ghi chú thuyết trình:** Tách đầu sách và bản sao để quản lý nhiều cuốn cùng tựa. Flyway giúp môi trường nào cũng dựng schema giống nhau. Migration V1 đến V6 đã chạy thật trên PostgreSQL 16 tạm.

## Slide 9. Chức năng chính

- Sách: CRUD, ảnh bìa, tìm không dấu, import/export Excel
- Độc giả: hồ sơ, loại thẻ, hạn thẻ
- Mượn, trả, tính phạt trễ hạn, hư hỏng, mất
- Đặt trước theo hàng đợi, gia hạn
- Biên nhận phạt PDF tiếng Việt

**Gợi ý hình:** sơ đồ quy trình mượn, trả, phạt (`docs/analysis/03-quy-trinh.md`) và ảnh chụp màn hình mượn trả.

**Ghi chú thuyết trình:** Quy định mượn mặc định: 14 ngày, tối đa 5 sách (sinh viên) và 10 (giảng viên), phạt 5.000 đồng mỗi ngày, gia hạn 1 lần; Admin chỉnh được. Mỗi nghiệp vụ có kiểm tra điều kiện và thông báo lỗi tiếng Việt.

## Slide 10. Báo cáo, dashboard, thông báo, gợi ý

- Dashboard thống kê (biểu đồ recharts)
- Báo cáo xuất PDF và Excel
- Job 07:00 nhắc hạn trả qua thông báo và email
- Gợi ý sách cho độc giả

**Gợi ý hình:** ảnh chụp dashboard, chuông thông báo, email trong Mailpit.

**Ghi chú thuyết trình:** Nhắc hạn chạy tự động trước hạn 2 ngày và ngày đầu quá hạn. Ở môi trường dev email gửi vào Mailpit nên xem được ngay. Gợi ý dựa trên lịch sử mượn của độc giả.

## Slide 11. Quy trình làm việc

- Jira project KAN: epic, story, sub-task
- Mỗi ticket một nhánh `feature/KAN-xx-...`
- Commit luôn bắt đầu bằng `KAN-xx`
- Hợp nhất `--no-ff` vào `develop`, có review
- CI GitHub Actions

**Gợi ý hình:** ảnh bảng Kanban Jira và đồ thị nhánh Git.

**Ghi chú thuyết trình:** Mọi thay đổi truy vết được tới ticket. Việc chia theo mảng frontend, backend, DevOps, QA, BA bằng label. Ticket chuyển In Progress khi bắt đầu và Done sau khi hợp nhất.

## Slide 12. Kiểm thử

- Frontend: 283 test, 283 đạt (26 tệp)
- Coverage frontend: 100% dòng (`auth`, `api`, `utils`, `hooks`)
- Backend: 57 lớp, 395 `@Test`, chưa chạy trên CI
- 258 test case thủ công, chưa thực hiện
- Newman 24 request chạy trong CI

**Gợi ý hình:** bảng số liệu ở đầu tài liệu này, ảnh báo cáo coverage.

**Ghi chú thuyết trình:** Nói rõ phần nào đã đo và phần nào chưa. Test backend đã viết nhưng chưa build được trên môi trường của nhóm. Phạm vi coverage chỉ gồm 4 thư mục logic dùng chung, không gồm các trang giao diện.

## Slide 13. Triển khai

- Dev: Docker Compose (PostgreSQL, Keycloak, Mailpit)
- Production: `docker-compose.prod.yml` kèm reverse proxy HTTPS
- Dockerfile cho backend và frontend (nginx)
- Cấu hình bằng biến môi trường

**Gợi ý hình:** sơ đồ triển khai (`docs/analysis/07-kien-truc.md` mục 3.1 và 3.2).

**Ghi chú thuyết trình:** Một lệnh dựng được hạ tầng phát triển. Phương án thay thế là Render/Railway cho backend và Vercel cho frontend. Các tệp cấu hình đã có nhưng chưa deploy trực tuyến.

## Slide 14. Demo (5 phút)

- Khách: tra cứu sách không cần đăng nhập
- Độc giả `docgia1`: đặt trước, gia hạn, xem phạt
- Thủ thư `thuthu1`: lập phiếu mượn, trả trễ, thu phạt
- Admin `admin1`: chỉnh ma trận quyền, xem nhật ký

**Gợi ý hình:** ảnh chụp từng bước dự phòng nếu demo lỗi.

**Ghi chú thuyết trình:** Kịch bản: (1) 0:00 khách tra cứu; (2) 1:00 đăng nhập độc giả, đặt trước; (3) 2:00 thủ thư mượn, trả trễ, sinh phạt; (4) 3:30 Admin bỏ quyền của thủ thư, đăng nhập lại và thấy menu biến mất; (5) 4:30 xem nhật ký. Tài khoản dev: `admin1 / Admin@123`, `thuthu1 / Thuthu@123`, `docgia1 / Docgia@123` (chỉ dùng ở máy local).

## Slide 15. Kết quả đạt được

- Hoàn thành toàn bộ chức năng backend và frontend
- 41 FR, khoảng 73 endpoint REST
- Frontend 283 test đạt, coverage dòng 100% (logic dùng chung)
- Bộ tài liệu SRS, use case, kiến trúc, 258 test case

**Gợi ý hình:** ảnh tổng hợp các màn hình chính.

**Ghi chú thuyết trình:** Nhóm hoàn thành đủ phạm vi đã đặt ra. Phần tài liệu bám sát mã nguồn thực tế.

## Slide 16. Hạn chế

- Backend chưa được build trên CI tại thời điểm viết
- Chưa deploy trực tuyến
- 258 test case thủ công chưa chạy
- Chưa kiểm hiệu năng 10.000 đầu sách
- Chưa có app di động, chưa tích hợp thanh toán

**Gợi ý hình:** bảng "Phần chưa thực hiện" trong `docs/testing/03-ket-qua-kiem-thu.md` mục 6.

**Ghi chú thuyết trình:** Nói trung thực: môi trường của nhóm không tải được Maven và không có Docker nên chưa có số test backend. Kế hoạch là chạy CI, sửa lỗi nếu có (ticket KAN-150) rồi mới công bố số liệu.

## Slide 17. Hướng phát triển

- Chạy CI, sửa lỗi, triển khai trực tuyến
- Thực hiện vòng kiểm thử thủ công
- Mượn sách bằng thẻ, quét mã vạch bằng camera
- Ứng dụng di động, nhắc hạn qua tin nhắn
- Phân quyền theo phạm vi (chi nhánh, kho)

**Gợi ý hình:** sơ đồ lộ trình đơn giản.

**Ghi chú thuyết trình:** Ưu tiên trước mắt là hoàn tất kiểm thử và triển khai. Các mở rộng sau tận dụng được kiến trúc phân quyền sẵn có.

## Slide 18. Cảm ơn và hỏi đáp

- Cảm ơn GVHD [Tên GV] và hội đồng
- Mã nguồn: github.com/quang2510000212/CNPN_QUANLYTIEMSACH
- Tài liệu: thư mục `docs/`
- Xin mời hội đồng đặt câu hỏi

**Gợi ý hình:** mã QR tới repo.

**Ghi chú thuyết trình:** Cảm ơn và mời câu hỏi. Chuẩn bị sẵn máy chạy demo và mục câu hỏi phản biện bên dưới.

---

## Câu hỏi phản biện dự kiến

| # | Câu hỏi | Gợi ý trả lời ngắn |
|---|---|---|
| 1 | Vì sao dùng Keycloak thay vì tự viết đăng nhập? | Tránh tự xử lý mật khẩu, khóa tài khoản, quên mật khẩu; theo chuẩn OIDC; backend chỉ cần kiểm tra JWT. |
| 2 | "Phân quyền động" khác gì phân quyền cố định? | Vai trò nằm ở Keycloak, quyền chi tiết ở bảng `role_permissions`; Admin sửa ma trận trên giao diện, không cần sửa mã hay build lại. |
| 3 | Ẩn nút ở frontend có đủ an toàn không? | Không. Chỉ để tiện dùng; bảo vệ thật là `@PreAuthorize` ở backend, trả 401/403 và có test truy cập trái phép. |
| 4 | Khi đổi quyền của vai trò thì hiệu lực khi nào? | Backend ánh xạ vai trò trong token sang quyền ở DB, nên quyền do Admin sửa là nguồn sự thật; frontend lấy lại danh sách quyền qua `/api/me/permissions` khi tải lại. Khi Admin lưu ma trận, backend xóa cache quyền (`PermissionService.evictCache()`), nên quyền mới có hiệu lực ngay từ request API kế tiếp mà không cần đăng nhập lại; menu FE cập nhật khi tải lại `/api/me/permissions`. |
| 5 | Vì sao dùng PKCE, không dùng client secret? | SPA là client công khai, không giữ được bí mật; PKCE chống đánh cắp authorization code. |
| 6 | Backend chưa chạy test, sao tin là đúng? | Chưa tin tuyệt đối. Đã viết 395 `@Test` và integration test, đã rà biên dịch và chạy migration thật trên PostgreSQL; số liệu sẽ có khi CI chạy. Nhóm nêu rõ đây là hạn chế. |
| 7 | Coverage 100% có nghĩa toàn bộ frontend được test? | Không. Chỉ đo 4 thư mục logic dùng chung (`auth`, `api`, `utils`, `hooks`); trang giao diện có test riêng nhưng không nằm trong số này. |
| 8 | Hai thủ thư cùng mượn cuốn sách cuối cùng thì sao? | Truy vấn bản sao dùng khóa ghi bi quan (`PESSIMISTIC_WRITE`) trong giao dịch, nên chỉ một phiếu giữ được bản sao; phiếu còn lại nhận lỗi. Luồng lập phiếu (`LoanService`) đọc bản sao bằng `findAllByBarcodeForUpdate` có khóa này rồi mới kiểm tra trạng thái AVAILABLE. |
| 9 | Tiền phạt tính thế nào? | Số ngày trễ × mức phạt mỗi ngày (mặc định 5.000 đồng); hư hỏng và mất tính theo tỷ lệ giá sách (0,5 và 1,0); Admin chỉnh quy định. |
| 10 | Bảo mật khi triển khai thật cần làm gì? | Đổi hoặc xóa client `thuvien-api-test` và tài khoản demo, đổi secret, dùng HTTPS; xem `docs/trien-khai.md`. |
