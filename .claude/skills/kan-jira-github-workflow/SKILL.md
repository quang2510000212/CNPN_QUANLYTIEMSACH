---
name: kan-jira-github-workflow
description: Quy trình bắt buộc khi làm ticket Jira KAN của đồ án Thư viện RBAC (monorepo backend Spring Boot + frontend ReactJS) - điều phối subagent FE/BE, chuyển trạng thái Jira, commit có mã KAN, review trước khi merge và push GitHub. Dùng mỗi khi làm, giao, review, commit hoặc push code trong repo này.
---

# Quy trình Jira KAN + GitHub (đồ án Thư viện RBAC)

## Thông tin cố định

| Mục | Giá trị |
|---|---|
| Jira site | https://hutech-team-zrrxvogn.atlassian.net |
| Jira cloudId | `579f71eb-f839-4ea9-8f52-247d526b98df` |
| Project | `KAN` (epic KAN-4→14, story KAN-15→52, sub-task KAN-53→161) |
| GitHub | https://github.com/quang2510000212/CNPN_QUANLYTIEMSACH |
| Nhánh | `main` (ổn định, cuối sprint), `develop` (tích hợp), `feature/KAN-xx-mo-ta`, `bugfix/KAN-xx-mo-ta` |
| Stack | `frontend/` ReactJS (Vite, Ant Design, React Router, Axios, keycloak-js) · `backend/` Spring Boot 3, Java 21, Maven · PostgreSQL + Flyway · Keycloak realm `thu-vien` (`infra/`) |

Lọc ticket theo mảng: `project = KAN AND labels = role-backend` / `role-frontend` / `role-db-devops` / `role-tester-qa` / `role-ba-po`; theo tuần: `labels = tuan-N`. Tiêu đề sub-task có tiền tố `[BE]`, `[FE]`, `[DEVOPS]`, `[QA]`, `[BA]`.

## Vai trò

Đọc `memory.md` (trạng thái + kế hoạch wave) và `rule.md` (phân công model) trước. Cập nhật `memory.md` sau mỗi wave.

- **Điều phối (phiên chính, model mặc định):** chọn ticket, chuyển trạng thái Jira, tạo nhánh/worktree, giao việc, review, merge, commit, push. Chỉ điều phối mới merge vào `develop` và push.
- **Subagent BE (model `sonnet`):** chỉ sửa trong `backend/` (và `infra/` nếu ticket `[DEVOPS]` được giao), trong worktree của mình.
- **Subagent FE (model `sonnet`):** chỉ sửa trong `frontend/`, trong worktree của mình.
- Subagent không gọi Jira, không push, không merge; chỉ commit trên nhánh feature của mình rồi báo cáo.

## Quy tắc bắt buộc

0. **Tra đúng mã ticket** trong `docs/jira-ticket-map.md` (hoặc JQL `project = KAN AND summary ~ "..."`) trước khi chuyển trạng thái hay commit. Không tự suy ra số từ thứ tự.
1. **Trước khi bắt đầu ticket:** chuyển ticket (sub-task, và story cha nếu đang To Do) sang **In Progress** bằng `transitionJiraIssue` với `targetStatus: {"name": "In Progress"}`.
2. **Mỗi ticket một nhánh:** `feature/KAN-xx-mo-ta-ngan` tạo từ `develop`. Các ticket nối tiếp nhau giao cho cùng một subagent có thể làm trên một nhánh (`feature/KAN-74-KAN-79-...`), nhưng **mỗi commit chỉ thuộc một ticket** và bắt đầu bằng đúng mã đó. Subagent làm trong worktree riêng: `git worktree add ../wt-<fe|be> -b feature/KAN-xx-... develop`.
3. **Commit phải bắt đầu bằng mã ticket:** `KAN-xx <mô tả ngắn, tiếng Việt không dấu hoặc có dấu>`. Nhiều ticket thì ghi đủ: `KAN-75 KAN-78 ...`. Không commit không có mã KAN.
4. **Review trước khi merge** (điều phối làm): đọc `git diff develop...feature/KAN-xx`, kiểm theo checklist dưới; chưa đạt thì trả lại subagent kèm nhận xét cụ thể.
5. **Merge:** `git checkout develop && git merge --no-ff feature/KAN-xx -m "KAN-xx Merge <mô tả>"`, rồi `git push origin develop` (dùng `-c push.negotiate=true`).
6. **Sau khi push thành công:** chuyển ticket sang **Done**; khi mọi sub-task của story đã Done thì chuyển story sang Done. Push chưa được thì giữ In Progress và báo người dùng.
7. Cuối mỗi tuần (sprint): merge `develop` → `main`, tag `v0.<tuần>.0`.

## Checklist review

- Đúng phạm vi ticket và đạt tiêu chí chấp nhận ghi trong story Jira (đọc bằng `getJiraIssue`).
- Chỉ đụng thư mục của mảng mình; không commit file build (`node_modules/`, `target/`, `dist/`), không commit bí mật thật (`.env`).
- Backend: endpoint mới có `@PreAuthorize("hasAuthority('...')")` đúng mã quyền trong bảng `permissions`; thay đổi CSDL qua migration Flyway mới `V<n>__mo_ta.sql` (không sửa migration cũ); có test JUnit/MockMvc cho logic chính; lỗi trả JSON thống nhất.
- Frontend: gọi API qua `src/api/client.js` (tự gắn Bearer token); ẩn/hiện menu, nút, route theo quyền từ `/api/me/permissions` (`usePermission`); có trạng thái loading/rỗng/lỗi; `npm run lint` và `npm run build` qua.
- Commit message có mã KAN.

## Mẫu giao việc cho subagent

Gọi Agent với `model: "sonnet"`, chạy nền, prompt gồm: mã ticket + tiêu đề + tiêu chí chấp nhận (chép từ Jira), đường dẫn worktree và nhánh, phạm vi thư mục được sửa, lệnh kiểm tra phải chạy (`npm run lint && npm test -- --run && npm run build` cho FE; `mvn -B verify` cho BE nếu Maven tải được thư viện), yêu cầu commit với mã KAN, và báo cáo cuối gồm: file đã đổi, lệnh kiểm tra đã chạy và kết quả, điểm còn thiếu. Nhắc subagent không gọi Jira, không push, không merge.

## Lưu ý môi trường

- Phiên cloud có thể không tải được thư viện Maven (repo.maven.apache.org bị chặn): khi đó backend không build được tại chỗ, phải nói rõ "chưa build" trong báo cáo và để CI GitHub Actions kiểm tra.
- Push cần Claude GitHub App được cài cho repo; nếu push bị từ chối, báo người dùng cài tại https://github.com/apps/claude/installations/select_target.
