# Hướng dẫn tích hợp GitHub + Jira để giảng viên theo dõi

Jira là nơi quản lý công việc chính (epic, user story, sub-task, sprint). GitHub chứa source code. Ứng dụng **GitHub for Jira** nối hai bên: mỗi nhánh, commit, pull request có mã Jira (ví dụ `KAN-78`) sẽ tự hiện trong issue Jira tương ứng.

## Hiện trạng Jira (đã tạo sẵn)

Site: https://hutech-team-zrrxvogn.atlassian.net – project **KAN**

| Loại | Số lượng | Mã |
|---|---|---|
| Epic | 11 | KAN-4 → KAN-14 |
| User story | 38 | KAN-15 → KAN-52 |
| Sub-task | 109 | KAN-53 → KAN-161 |

Sub-task tách riêng theo mảng, có tiền tố trong tiêu đề và nhãn:

| Tiền tố | Nhãn | Số sub-task |
|---|---|---|
| `[BE]` Backend Spring Boot | `role-backend` | 32 |
| `[FE]` Frontend ReactJS | `role-frontend` | 31 |
| `[DEVOPS]` PostgreSQL, Keycloak, Docker, CI | `role-db-devops` | 16 |
| `[QA]` Kiểm thử | `role-tester-qa` | 17 |
| `[BA]` Phân tích, tài liệu | `role-ba-po` | 13 |

Mỗi issue còn có nhãn epic (`EP-03`) và nhãn tuần (`tuan-3`). Story points ghi trong mô tả mỗi story.

KAN-1, KAN-2, KAN-3 là issue mẫu Jira tự tạo, có thể xóa.

---

## Bước 1 – Bật Sprint cho project KAN

Project KAN đang là bảng **Kanban** (không có sprint, không có trường Story points). Để thầy xem được burndown theo tuần:

1. Vào project KAN → **Project settings** (hoặc **Space settings**) → **Features**.
2. Bật **Sprints** (và **Estimation** nếu có). Board chuyển sang có Backlog + Sprint.
3. Tạo 8 sprint: `KAN Sprint 1 (Tuan 1)` … `KAN Sprint 8 (Tuan 8)`, mỗi sprint 1 tuần.
4. Đưa issue vào sprint: lọc JQL `project = KAN AND labels = tuan-1` → chọn tất cả → kéo vào Sprint 1 (hoặc **Bulk change**). Làm tương tự cho các tuần.

Bật xong có thể nhắn Claude để tự tạo sprint, gán issue và điền Story points cho 38 story.

## Bước 2 – Phân công

Giao (assign) sub-task cho từng thành viên theo nhãn:

- Backend: `project = KAN AND labels = role-backend`
- Frontend: `project = KAN AND labels = role-frontend`
- DevOps, QA, BA tương tự.

Mời thành viên và giảng viên: **Settings → User management → Invite users**, thêm vào project KAN (giảng viên có thể để quyền Viewer).

## Bước 3 – Tạo repo GitHub và chép bộ khung

1. Tạo repo, ví dụ `thu-vien-rbac`. Chép toàn bộ thư mục này vào repo (README, CONTRIBUTING, `docs/`, `jira/`, `github/`).
   **Đổi tên thư mục `github/dot-github` thành `.github` và đặt ở gốc repo** (chứa CI GitHub Actions, mẫu PR, mẫu issue). Trên Windows: `move github\dot-github .github`.
2. Cấu trúc code đề xuất: `backend/` (Spring Boot, Maven), `frontend/` (ReactJS, Vite), `infra/` (docker-compose.yml, realm-thu-vien.json).
3. Tạo nhánh `develop`.
4. Settings → Branches → rule cho `main`: bắt buộc pull request, tối thiểu 1 approval, bắt buộc CI pass.
5. Thêm thành viên làm collaborator. Giảng viên: nếu repo private, mời làm collaborator hoặc tạo Organization và cấp quyền Read.

## Bước 4 – Kết nối GitHub for Jira

1. Trong Jira: **Apps** → **Explore more apps** → tìm **GitHub for Jira** (của Atlassian) → **Get app**.
2. Mở app → **Connect GitHub organization** → đăng nhập GitHub → chọn tài khoản/organization chứa repo → cài GitHub App cho repo `thu-vien-rbac`.
3. Đợi đồng bộ xong. Mở một issue Jira, phần **Development** sẽ hiện nhánh/commit/PR.

## Bước 5 – (Tùy chọn) Tạo issue song song trên GitHub

Nếu thầy muốn xem cả trên GitHub Issues/Projects:

```powershell
# Cài GitHub CLI: https://cli.github.com
gh auth login
cd github
powershell -ExecutionPolicy Bypass -File .\tao-github-issues.ps1 -Repo "ten-tai-khoan/thu-vien-rbac" -StartDate "2026-12-14"
```

Script tạo nhãn, 8 milestone `Tuần 1` … `Tuần 8` và 49 issue (11 epic + 38 story). Tiêu đề mỗi issue bắt đầu bằng mã Jira (ví dụ `KAN-21 [US-03.1] …`) và có link về Jira. Chạy lại không bị trùng.

> Nên dùng Jira làm nơi cập nhật trạng thái chính; issue GitHub chỉ để tham chiếu.

> File `jira/backlog-jira-import.csv` là bản dự phòng. Backlog **đã có sẵn trên Jira**, đừng import lại để tránh trùng.

## Bước 6 – Quy ước làm việc hằng ngày

| Việc | Quy ước | Ví dụ |
|---|---|---|
| Tạo nhánh | `feature/<MÃ-JIRA>-mo-ta-ngan` | `feature/KAN-79-keycloak-react` |
| Sửa lỗi | `bugfix/<MÃ-JIRA>-mo-ta` | `bugfix/KAN-150-sai-tien-phat` |
| Commit | bắt đầu bằng mã Jira | `KAN-78 cau hinh resource server` |
| Smart commit | ghi chú, log giờ, chuyển trạng thái | `KAN-78 #comment xong JwtConverter #time 2h #done` |
| Pull request | tiêu đề có mã Jira, merge vào `develop` | `KAN-78 Spring Security Resource Server` |
| Cuối sprint | merge `develop` → `main`, tạo tag | `v0.3.0` (tuần 3) |

Mỗi bạn ghi mã của **sub-task mình làm** (ví dụ `[BE]` KAN-78, `[FE]` KAN-79), không ghi mã story chung, để thầy thấy rõ ai làm phần Backend, ai làm Frontend.

Smart commit chỉ chạy khi email commit trùng email tài khoản Jira: `git config user.email "email-jira@..."`.

## Giảng viên xem được gì

- **Board**: trạng thái từng task trong sprint hiện tại, lọc nhanh theo Backend/Frontend.
- **Timeline**: 11 epic trải theo 8 tuần.
- **Reports** (sau khi bật Sprint): Burndown từng sprint, Velocity giữa các sprint.
- **Development panel** trong mỗi issue: ai commit gì, PR nào, đã merge chưa.
- **GitHub**: Insights → Contributors, Actions (kết quả CI), Milestones.
