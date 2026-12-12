# memory.md – Trạng thái dự án (đọc đầu tiên khi mở phiên mới)

> Cập nhật sau mỗi wave. Đọc file này + `rule.md` + `CLAUDE.md` là đủ để làm tiếp, KHÔNG cần đọc lại lịch sử chat hay toàn bộ code.

Cập nhật lần cuối: 2026-12-13 (+07) – sau Wave 6 backend + Wave 5 frontend.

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

- **Toàn bộ chức năng nghiệp vụ BE + FE đã xong** (Wave 1–5): xác thực Keycloak, RBAC động, audit, quản trị vai trò/quyền/người dùng, danh mục, sách (+ảnh bìa, tìm không dấu), bản sao, độc giả, mượn/trả/đặt trước/gia hạn/phạt (+biên nhận PDF tiếng Việt), quy định mượn, import/export Excel, dashboard (recharts), báo cáo PDF/Excel, thông báo + job nhắc hạn email (Mailpit), gợi ý sách. FE 157 test pass.
- **Wave 6 BE xong**: rà soát biên dịch toàn bộ (KAN-150, vẫn để In Progress tới khi build thật), integration test Testcontainers (`ThuVienApplicationIT`, failsafe), unit test bổ sung, CI `mvn verify` + JaCoCo summary + job `api-test` chạy Newman (`tests/postman/`, client realm `thuvien-api-test` CHỈ dev/CI), `backend/Dockerfile`, `infra/docker-compose.prod.yml`, `infra/.env.prod.example`, `docs/trien-khai.md`. Migration V1..V6 đã chạy thật trên PostgreSQL 16 tạm (agent BE tự dựng).
- **Story Done**: KAN-22, 26, 28, 29, 31, 34, 35, 36, 38, 39, 40, 42, 43, 46.
- Tra trạng thái từng sub-task trên Jira (JQL `project = KAN AND status != Done ORDER BY key`) thay vì liệt kê ở đây.

## 4. Rủi ro / việc treo

1. **Backend CHƯA build/test thật bằng Maven**: Maven Central bị chặn ở môi trường cloud; GitHub Actions chưa có lần chạy nào (người dùng cần bật Actions hoặc cho phép domain `repo.maven.apache.org`). Khi build được: sửa lỗi dưới KAN-150.
2. Testcontainers với Docker Engine mới có thể cần `api.version=1.44` (CI đã đặt) hoặc nâng testcontainers.
3. Realm dev có client test + user demo + secret dev: trước khi deploy thật phải đổi/xóa (xem `docs/trien-khai.md`).
4. Quyết định đã chốt: `unpaidFines` = SỐ KHOẢN (riêng dashboard `unpaidFinesTotal` = tiền); POST tạo 201, DELETE 204; `GET /api/admin/roles` cho ROLE_MANAGE hoặc USER_MANAGE; xóa sách/bản sao 409 nếu có lịch sử; chi tiết sách public `/sach/:id`; biên nhận chỉ khi PAID (400); import skipErrors=false có lỗi → 200, imported=0.
5. Commit từ Wave 6 có trailer `Co-Authored-By: Claude Sonnet 5.5` (subagent viết) — đúng, giữ nguyên.

## 5. Bước tiếp theo

| Việc | Trạng thái |
|---|---|
| FE Wave 6: KAN-149 sửa lỗi/lint, KAN-154 responsive, KAN-143 test + coverage, KAN-152 Dockerfile + nginx FE | **đang chạy** |
| Tài liệu BA (agent BE): KAN-57, 58, 59, 60, 61, 62, 63, 68, 70 → `docs/analysis/` | **đang chạy** |
| Tài liệu QA (agent BE, sau BA): KAN-64 review SRS, 139 test plan, 140 test case; các ticket QA test case theo module KAN-80, 88, 91, 94, 99, 106, 112, 115, 124, 133 → `docs/testing/`; KAN-157 tổng hợp | kế tiếp |
| KAN-155 cập nhật SRS bản cuối, KAN-158 slide bảo vệ (có thể làm bằng Slides artifact) | sau QA |
| Kết thúc: merge develop → main, tag v1.0.0 (KAN-161), cập nhật README | cuối |

**Không làm được từ phiên Claude** (để To Do, báo người dùng): KAN-54 bật Sprint + mời giảng viên, KAN-55 cài GitHub for Jira, KAN-71/72 Figma, KAN-148 manual test thật, KAN-151/153 deploy thật + smoke test (cần tài khoản), KAN-159 video, KAN-160 diễn tập. KAN-152 chỉ làm phần cấu hình build.

## 6. Cách làm một wave (tóm tắt)

1. `git fetch` kiểm tra remote (người dùng có thể sửa trên GitHub) → merge nếu có.
2. Tra mã trong `docs/jira-ticket-map.md` → chuyển sub-task (+story cha) sang In Progress.
3. `git worktree add ../wt-be -b feature/KAN-xx-... develop` (và `../wt-fe`).
4. Giao 2 Agent `model: "sonnet"`, chạy nền, prompt: ticket + tiêu chí + contract + phạm vi thư mục + lệnh kiểm tra + mẫu commit (2 dòng Co-Authored-By / Claude-Session) + báo cáo ngắn.
5. Review (Opus): spot-check rủi ro, chạy lại lint/test/build FE, đối chiếu contract → merge `--no-ff` → push → Done trên Jira → cập nhật file này.
