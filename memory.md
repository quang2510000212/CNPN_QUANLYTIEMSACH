# memory.md – Trạng thái dự án (đọc đầu tiên khi mở phiên mới)

> Cập nhật sau mỗi wave. Đọc file này + `rule.md` + `CLAUDE.md` là đủ để làm tiếp, KHÔNG cần đọc lại lịch sử chat hay toàn bộ code.

Cập nhật lần cuối: 2026-12-12 23:40 (+07) – sau Wave 3.

## 1. Dự án

- Đề tài **LV23-038** – Website hỗ trợ hệ thống phân quyền vai trò trong thư viện (đồ án CNPM, nhóm 5 SV, 8 tuần).
- Stack: `frontend/` ReactJS (Vite, Ant Design 6, React Router 7, Axios, keycloak-js, Vitest, oxlint) · `backend/` Spring Boot 3.5.6, Java 21, Maven · PostgreSQL 16 + Flyway · Keycloak 26 (realm `thu-vien`) · Mailpit (SMTP dev) – `infra/docker-compose.yml`.
- GitHub: https://github.com/quang2510000212/CNPN_QUANLYTIEMSACH (monorepo; nhánh `main`, `develop`, `feature/KAN-xx-...`).
- Jira: https://hutech-team-zrrxvogn.atlassian.net, project **KAN**, cloudId `579f71eb-f839-4ea9-8f52-247d526b98df`. Bảng Kanban (chưa bật Sprint). Trạng thái: To Do → In Progress → Done.
- **Tra mã ticket**: `docs/jira-ticket-map.md` (epic KAN-4→14, story KAN-15→52, sub-task KAN-53→161). Không tự suy số.

## 2. Tài liệu chính trong repo

| File | Nội dung |
|---|---|
| `docs/api-contract.md` | **Hợp đồng API FE↔BE** (endpoint, mã quyền, phân trang, lỗi, route FE). Nguồn sự thật. |
| `docs/erd.md`, `docs/data-dictionary.md` | ERD Mermaid, mô tả bảng |
| `docs/jira-ticket-map.md` | Mã ticket chính thức |
| `docs/jira-commit-mapping.md` | 8 commit đầu ghi nhầm mã ticket (đã ghi chú trên Jira, không viết lại lịch sử) |
| `docs/huong-dan-github-jira.md`, `docs/00-phan-tich-chon-de-tai.md` | Hướng dẫn quy trình, lý do chọn đề tài |
| `.claude/skills/kan-jira-github-workflow/SKILL.md` | Quy trình bắt buộc (Jira In Progress/Done, commit KAN-xx, review, merge --no-ff) |

## 3. Đã xong (Done trên Jira, đã merge vào develop và push)

- **Sub-task Done**: KAN-53, 56, 65, 66, 67, 69, 73, 74, 75, 76, 77, 78, 79, 81, 82, 83, 84, 85, 86, 87, 89, 90, 92, 93, 95, 96, 97, 98, 100, 101, 102, 103, 104, 105, 107, 122, 123.
- **Story Done**: KAN-22, 26, 28, 29.
- **In Progress (để mở)**: KAN-150 ([BE] Sửa lỗi backend – dùng cho các bản sửa lỗi), story KAN-15, 18, 19, 20, 21, 23, 24, 25, 27, 30, 31, 37 (còn sub-task QA/BA/FE chưa làm).
- Chức năng đã có: đăng nhập Keycloak (PKCE), ánh xạ vai trò→quyền (bảng role_permissions, cache), lỗi JSON thống nhất, audit log (AOP + kéo sự kiện Keycloak), quản trị vai trò/ma trận quyền/người dùng (Keycloak Admin REST qua RestClient), danh mục, sách (+ảnh bìa, tìm kiếm không dấu `unaccent`), bản sao, độc giả, `/api/me` (+đồng bộ hồ sơ độc giả), `/api/me/loans`, `/api/me/fines`; FE có đủ màn hình tương ứng (88 test FE pass).
- Flyway: V1 quyền, V2 schema nghiệp vụ, V3 dữ liệu mẫu, V4 con trỏ sự kiện audit, V5 unaccent. Migration mới tiếp theo: **V6**.

## 4. Rủi ro / việc treo

1. **Backend CHƯA build lần nào**: Maven Central bị chặn trong môi trường cloud; GitHub Actions chưa chạy (chưa bật Actions?). Người dùng đã được nhờ: bật Actions, thêm domain `repo.maven.apache.org` ở Settings → Capabilities. Khi build được: chạy `cd backend && mvn -B verify` và sửa lỗi biên dịch trước khi làm tiếp (ticket KAN-150).
2. `GET /api/books/{id}/similar` chưa public trong SecurityConfig → làm cùng KAN-137.
3. Quyết định đã chốt: `unpaidFines` = SỐ KHOẢN phạt; POST tạo trả 201, DELETE trả 204; `GET /api/admin/roles` cho ROLE_MANAGE hoặc USER_MANAGE; xóa sách/bản sao trả 409 nếu có lịch sử mượn/đặt trước; route chi tiết sách public `/sach/:id`, quản lý `/sach`.
4. DTO `FineResponse`, `ReaderRef` đang ở `backend/.../loan/service` – wave mượn trả dùng lại, không tạo trùng tên.

## 5. Bước tiếp theo (kế hoạch wave)

| Wave | BE (sonnet) | FE (sonnet) |
|---|---|---|
| **4 – kế tiếp** | KAN-111 API loan-rules · KAN-109 lập phiếu mượn · KAN-113 trả sách + phạt · KAN-116 đặt trước + hàng đợi · KAN-118 gia hạn · KAN-120 quản lý phạt + biên nhận PDF | KAN-108 trang cá nhân (đang mượn, lịch sử, phạt) · KAN-119 gia hạn · KAN-117 đặt trước của tôi · KAN-110 lập phiếu mượn (+ màn hình quy định mượn trong /quan-tri/vai-tro) · KAN-114 trả sách · KAN-121 khoản phạt + biên nhận |
| 5 | KAN-125 import Excel · KAN-127 export · KAN-129 dashboard · KAN-131 báo cáo PDF/Excel · KAN-134 job nhắc hạn + email · KAN-135 thông báo · KAN-137 gợi ý + similar public | KAN-126 import · KAN-128 export · KAN-130 dashboard · KAN-132 báo cáo · KAN-136 chuông thông báo · KAN-138 gợi ý / sách tương tự |
| 6 | KAN-141, 142 unit test · KAN-145 integration Testcontainers · KAN-144, 147 CI coverage + Newman · KAN-150 sửa lỗi · Dockerfile BE/FE (chuẩn bị KAN-151/152) · KAN-156 báo cáo triển khai | KAN-143 test FE · KAN-154 responsive · KAN-149 sửa lỗi FE |
| 7 – tài liệu | QA (BE agent): KAN-64, 80, 88, 91, 94, 99, 106, 112, 115, 124, 133, 139, 140, 146, 148, 157 | BA (FE agent): KAN-57, 58, 59, 60, 61, 62, 63, 68, 70, 155 |
| 8 – kết thúc | merge develop → main, tag v1.0.0 (KAN-161), slide (KAN-158, có thể làm bằng Slides) | |

**Không làm được từ phiên Claude** (để To Do, báo người dùng): KAN-54 bật Sprint + mời giảng viên, KAN-55 cài GitHub for Jira, KAN-71/72 Figma, KAN-151/152/153 deploy lên Render/Vercel (cần tài khoản), KAN-159 quay video, KAN-160 diễn tập.

## 6. Cách làm một wave (tóm tắt)

1. `git fetch` kiểm tra remote (người dùng có thể sửa trên GitHub) → merge nếu có.
2. Tra mã trong `docs/jira-ticket-map.md` → chuyển sub-task (+story cha) sang In Progress.
3. `git worktree add ../wt-be -b feature/KAN-xx-... develop` (và `../wt-fe`).
4. Giao 2 Agent `model: "sonnet"`, chạy nền, prompt: ticket + tiêu chí + contract + phạm vi thư mục + lệnh kiểm tra + mẫu commit (2 dòng Co-Authored-By / Claude-Session) + báo cáo ngắn.
5. Review (Opus): spot-check rủi ro, chạy lại lint/test/build FE, đối chiếu contract → merge `--no-ff` → push → Done trên Jira → cập nhật file này.
