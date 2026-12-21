# Bảng mã ticket Jira KAN

Sinh từ backlog, đã đối chiếu với Jira (epic KAN-4→14, story KAN-15→52, sub-task KAN-53→161). **Luôn tra mã ở đây hoặc bằng JQL trước khi commit, không tự suy ra số.**

## KAN-4 EP-01 Khởi động dự án & phân tích yêu cầu

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-15** | 1 | **US-01.1 Thiết lập GitHub, Jira và quy ước làm việc** |
| KAN-53 | 1 | [DEVOPS] Tạo repo GitHub, nhánh develop, branch protection cho main |
| KAN-54 | 1 | [BA] Tạo Jira project Scrum, import backlog, tạo 8 sprint, mời giảng viên |
| KAN-55 | 1 | [DEVOPS] Cài app GitHub for Jira và kiểm tra smart commit |
| KAN-56 | 1 | [BA] Viết CONTRIBUTING.md (quy ước branch/commit/PR) |
| **KAN-16** | 1 | **US-01.2 Khảo sát nghiệp vụ thư viện** |
| KAN-57 | 1 | [BA] Khảo sát quy trình mượn trả thực tế, lập biên bản |
| KAN-58 | 1 | [BA] Xác định actor và phạm vi hệ thống |
| KAN-59 | 1 | [BA] Vẽ sơ đồ quy trình (BPMN/Activity) mượn - trả - phạt |
| **KAN-17** | 1 | **US-01.3 Viết SRS và đặc tả use case** |
| KAN-60 | 1 | [BA] Viết SRS: yêu cầu chức năng |
| KAN-61 | 1 | [BA] Viết SRS: yêu cầu phi chức năng (bảo mật, hiệu năng, khả dụng) |
| KAN-62 | 1 | [BA] Vẽ sơ đồ use case tổng quát và phân rã |
| KAN-63 | 1 | [BA] Đặc tả các use case chính |
| KAN-64 | 1 | [QA] Review SRS, ghi nhận góp ý |

## KAN-5 EP-02 Thiết kế hệ thống

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-18** | 2 | **US-02.1 Thiết kế CSDL PostgreSQL và ERD** |
| KAN-65 | 2 | [DEVOPS] Vẽ ERD PostgreSQL |
| KAN-66 | 2 | [DEVOPS] Viết data dictionary |
| KAN-67 | 2 | [DEVOPS] Viết migration Flyway + seed dữ liệu mẫu |
| **KAN-19** | 2 | **US-02.2 Kiến trúc hệ thống, luồng xác thực Keycloak, API contract và ma trận quyền** |
| KAN-68 | 2 | [BE] Vẽ sơ đồ kiến trúc, sơ đồ triển khai và luồng OIDC |
| KAN-69 | 2 | [BE] Viết OpenAPI contract |
| KAN-70 | 2 | [BA] Lập ma trận vai trò x quyền |
| **KAN-20** | 2 | **US-02.3 Thiết kế UI/UX và khởi tạo khung dự án** |
| KAN-71 | 2 | [FE] Wireframe các màn hình chính |
| KAN-72 | 2 | [FE] Mockup Figma + style guide |
| KAN-73 | 2 | [FE] Khởi tạo khung ReactJS (layout, router, axios client) |
| KAN-74 | 2 | [BE] Khởi tạo khung Spring Boot (package, profile, cấu hình PostgreSQL, Flyway) |
| KAN-75 | 2 | [DEVOPS] Docker Compose PostgreSQL + Keycloak, tạo realm thu-vien và export JSON |
| KAN-76 | 2 | [DEVOPS] GitHub Actions CI cho Maven và npm |

## KAN-6 EP-03 Xác thực Keycloak & phân quyền vai trò (trọng tâm)

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-21** | 3 | **US-03.1 Đăng nhập / đăng xuất qua Keycloak** |
| KAN-77 | 3 | [DEVOPS] Cấu hình realm, client, realm roles, brute-force detection |
| KAN-78 | 3 | [BE] Cấu hình Spring Security Resource Server + JwtAuthenticationConverter đọc realm roles |
| KAN-79 | 3 | [FE] Tích hợp Keycloak vào ReactJS (keycloak-js): login, logout, refresh, gắn Bearer token vào Axios |
| KAN-80 | 3 | [QA] Test case đăng nhập (đúng, sai, bị khóa, hết hạn token) |
| **KAN-22** | 3 | **US-03.2 Đăng ký tài khoản độc giả, quên mật khẩu (Keycloak)** |
| KAN-81 | 3 | [DEVOPS] Cấu hình registration, forgot password, SMTP, default role READER |
| KAN-82 | 3 | [BE] API /api/me đồng bộ hồ sơ độc giả lần đăng nhập đầu |
| KAN-83 | 3 | [FE] Nút đăng ký và trang hoàn thiện hồ sơ sau đăng ký |
| **KAN-23** | 3 | **US-03.3 Quản lý vai trò và ma trận quyền** |
| KAN-84 | 3 | [DEVOPS] Bảng permissions, role_permissions + seed quyền (Flyway) |
| KAN-85 | 3 | [BE] Service gọi Keycloak Admin Client: CRUD realm role |
| KAN-86 | 3 | [BE] API ma trận quyền + ánh xạ role -> authorities có cache |
| KAN-87 | 3 | [FE] Màn hình quản lý vai trò và ma trận phân quyền |
| KAN-88 | 3 | [QA] Test case ma trận phân quyền |
| **KAN-24** | 3 | **US-03.4 Quản lý tài khoản người dùng (Keycloak Admin API)** |
| KAN-89 | 3 | [BE] API quản lý người dùng qua Keycloak Admin Client |
| KAN-90 | 3 | [FE] Màn hình quản lý người dùng |
| KAN-91 | 3 | [QA] Test case quản lý người dùng |
| **KAN-25** | 3 | **US-03.5 Kiểm tra quyền ở API và giao diện** |
| KAN-92 | 3 | [BE] @PreAuthorize cho endpoint + xử lý lỗi 401/403 thống nhất |
| KAN-93 | 3 | [FE] Hook usePermission, route guard, ẩn menu/nút theo quyền |
| KAN-94 | 3 | [QA] Test truy cập trái phép (401/403) |
| **KAN-26** | 5 | **US-03.6 Nhật ký hoạt động (audit log)** |
| KAN-95 | 5 | [BE] Ghi audit log bằng Spring AOP + đọc Keycloak login events |
| KAN-96 | 5 | [FE] Màn hình xem nhật ký |

## KAN-7 EP-04 Quản lý sách

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-27** | 3 | **US-04.1 Quản lý đầu sách** |
| KAN-97 | 3 | [BE] API CRUD đầu sách + upload ảnh |
| KAN-98 | 3 | [FE] Màn hình danh sách và form đầu sách |
| KAN-99 | 3 | [QA] Test case quản lý đầu sách |
| **KAN-28** | 3 | **US-04.2 Quản lý thể loại, tác giả, NXB** |
| KAN-100 | 3 | [BE] API CRUD danh mục |
| KAN-101 | 3 | [FE] Màn hình quản lý danh mục |
| **KAN-29** | 3 | **US-04.3 Quản lý bản sao sách** |
| KAN-102 | 3 | [BE] API quản lý bản sao |
| KAN-103 | 3 | [FE] Màn hình bản sao trong chi tiết đầu sách |

## KAN-8 EP-05 Quản lý độc giả

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-30** | 3 | **US-05.1 Quản lý độc giả và thẻ thư viện** |
| KAN-104 | 3 | [BE] API CRUD độc giả và thẻ |
| KAN-105 | 3 | [FE] Màn hình quản lý độc giả |
| KAN-106 | 3 | [QA] Test case quản lý độc giả |
| **KAN-31** | 4 | **US-05.2 Trang cá nhân độc giả** |
| KAN-107 | 4 | [BE] API hồ sơ và lịch sử của tôi |
| KAN-108 | 4 | [FE] Màn hình trang cá nhân |

## KAN-9 EP-06 Mượn - trả & phạt trễ hạn

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-32** | 4 | **US-06.1 Lập phiếu mượn** |
| KAN-109 | 4 | [BE] API lập phiếu mượn + kiểm tra quy tắc nghiệp vụ |
| KAN-110 | 4 | [FE] Màn hình lập phiếu mượn |
| KAN-111 | 4 | [DEVOPS] Bảng cấu hình quy định mượn (số ngày, số sách, mức phạt) |
| KAN-112 | 4 | [QA] Test case quy tắc mượn sách |
| **KAN-33** | 4 | **US-06.2 Trả sách và tính phạt** |
| KAN-113 | 4 | [BE] API trả sách + tính phạt |
| KAN-114 | 4 | [FE] Màn hình trả sách |
| KAN-115 | 4 | [QA] Test case tính phạt (biên: đúng hạn, trễ 1 ngày, hư hỏng) |
| **KAN-34** | 4 | **US-06.3 Đặt trước sách** |
| KAN-116 | 4 | [BE] API đặt trước + hàng đợi |
| KAN-117 | 4 | [FE] Nút đặt trước và danh sách đặt trước của tôi |
| **KAN-35** | 4 | **US-06.4 Gia hạn mượn online** |
| KAN-118 | 4 | [BE] API gia hạn |
| KAN-119 | 4 | [FE] Nút gia hạn ở trang cá nhân |
| **KAN-36** | 4 | **US-06.5 Quản lý và thu tiền phạt** |
| KAN-120 | 4 | [BE] API quản lý khoản phạt |
| KAN-121 | 4 | [FE] Màn hình khoản phạt + in biên nhận |

## KAN-10 EP-07 Tìm kiếm, lọc & import/export

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-37** | 4 | **US-07.1 Tra cứu sách** |
| KAN-122 | 4 | [BE] API tìm kiếm có phân trang, lọc, sắp xếp + index CSDL |
| KAN-123 | 4 | [FE] Trang tra cứu và chi tiết sách |
| KAN-124 | 4 | [QA] Test case tìm kiếm và lọc |
| **KAN-38** | 4 | **US-07.2 Import sách từ Excel** |
| KAN-125 | 4 | [BE] API import Excel (Apache POI) + validate |
| KAN-126 | 4 | [FE] Màn hình import + hiển thị lỗi theo dòng |
| **KAN-39** | 4 | **US-07.3 Export dữ liệu ra Excel** |
| KAN-127 | 4 | [BE] API export Excel |
| KAN-128 | 4 | [FE] Nút export trên các màn hình danh sách |

## KAN-11 EP-08 Dashboard, báo cáo & thông báo

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-40** | 5 | **US-08.1 Dashboard thống kê** |
| KAN-129 | 5 | [BE] API thống kê tổng hợp |
| KAN-130 | 5 | [FE] Trang dashboard với biểu đồ |
| **KAN-41** | 5 | **US-08.2 Báo cáo PDF/Excel** |
| KAN-131 | 5 | [BE] API báo cáo + xuất PDF (JasperReports/OpenPDF) và Excel (Apache POI) |
| KAN-132 | 5 | [FE] Màn hình chọn kỳ và xuất báo cáo |
| KAN-133 | 5 | [QA] Test case báo cáo (đối chiếu số liệu) |
| **KAN-42** | 5 | **US-08.3 Nhắc hạn trả sách** |
| KAN-134 | 5 | [BE] Job @Scheduled + gửi email nhắc hạn (Spring Mail) |
| KAN-135 | 5 | [BE] Thông báo trong ứng dụng (bảng notifications, API) |
| KAN-136 | 5 | [FE] Biểu tượng chuông và danh sách thông báo |

## KAN-12 EP-09 Gợi ý sách (mở rộng AI)

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-43** | 5 | **US-09.1 Gợi ý sách cho độc giả** |
| KAN-137 | 5 | [BE] Thuật toán gợi ý content-based + API |
| KAN-138 | 5 | [FE] Khối Gợi ý cho bạn và Sách tương tự |

## KAN-13 EP-10 Kiểm thử & chất lượng

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-44** | 6 | **US-10.1 Kế hoạch kiểm thử và bộ test case** |
| KAN-139 | 6 | [QA] Viết test plan |
| KAN-140 | 6 | [QA] Viết test case theo use case |
| **KAN-45** | 6 | **US-10.2 Unit test backend và frontend** |
| KAN-141 | 6 | [BE] Unit test module auth và phân quyền |
| KAN-142 | 6 | [BE] Unit test module mượn trả và tính phạt |
| KAN-143 | 6 | [FE] Unit test component và hook chính (Vitest + RTL) |
| KAN-144 | 6 | [DEVOPS] Báo cáo coverage JaCoCo trong CI |
| **KAN-46** | 6 | **US-10.3 Integration / API test** |
| KAN-145 | 6 | [BE] Integration test Spring Boot + Testcontainers cho luồng chính |
| KAN-146 | 6 | [QA] Viết bộ Postman collection cho luồng chính |
| KAN-147 | 6 | [DEVOPS] Tích hợp chạy test API trong CI |
| **KAN-47** | 6 | **US-10.4 Manual test và sửa lỗi** |
| KAN-148 | 6 | [QA] Chạy manual test và ghi bug lên Jira |
| KAN-149 | 6 | [FE] Sửa lỗi frontend |
| KAN-150 | 6 | [BE] Sửa lỗi backend |

## KAN-14 EP-11 Triển khai, tài liệu & bảo vệ

| Mã | Tuần | Việc |
|---|---|---|
| **KAN-48** | 7 | **US-11.1 Triển khai demo online** |
| KAN-151 | 7 | [DEVOPS] Triển khai Spring Boot, PostgreSQL và Keycloak (import realm) |
| KAN-152 | 7 | [FE] Triển khai frontend, cấu hình biến môi trường |
| KAN-153 | 7 | [QA] Smoke test trên môi trường demo |
| **KAN-49** | 7 | **US-11.2 Tối ưu giao diện** |
| KAN-154 | 7 | [FE] Rà soát responsive và trạng thái loading/rỗng/lỗi |
| **KAN-50** | 7 | **US-11.3 Hoàn thiện tài liệu** |
| KAN-155 | 7 | [BA] Cập nhật SRS và thiết kế theo bản cuối |
| KAN-156 | 7 | [DEVOPS] Viết báo cáo triển khai và hướng dẫn cài đặt |
| KAN-157 | 7 | [QA] Tổng hợp test case và kết quả |
| **KAN-51** | 8 | **US-11.4 Slide và video demo** |
| KAN-158 | 8 | [BA] Làm slide bảo vệ |
| KAN-159 | 8 | [FE] Quay và dựng video demo |
| **KAN-52** | 8 | **US-11.5 Bảo vệ và nộp đồ án** |
| KAN-160 | 8 | [BA] Diễn tập bảo vệ, chuẩn bị câu hỏi phản biện |
| KAN-161 | 8 | [DEVOPS] Tạo release v1.0.0 và nộp sản phẩm |
| KAN-162 | 7 | [DEVOPS] Docker Compose chạy toàn bộ hệ thống bằng 1 lệnh (con của KAN-48) |
