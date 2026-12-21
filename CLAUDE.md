# CLAUDE.md – Đồ án CNPM: Website hỗ trợ hệ thống phân quyền vai trò trong thư viện (LV23-038)

Monorepo: `backend/` Spring Boot 3 (Java 21, Maven) · `frontend/` ReactJS (Vite) · `infra/` PostgreSQL + Keycloak (Docker Compose) · `docs/` tài liệu · `jira/` backlog dự phòng.

**Mở phiên mới: đọc `memory.md` (trạng thái, bước tiếp theo) và `rule.md` (Opus 5.5 chỉ lên plan/review; Sonnet 5.5 subagent làm code và tác vụ nhẹ) trước khi làm gì.**

**Mọi việc code trong repo này phải theo skill `kan-jira-github-workflow`** (`.claude/skills/kan-jira-github-workflow/SKILL.md`). Tóm tắt:

- Làm theo ticket Jira project `KAN` (cloudId `579f71eb-f839-4ea9-8f52-247d526b98df`).
- Trước khi bắt đầu: chuyển ticket sang **In Progress**. Sau khi merge vào `develop` và push thành công: chuyển **Done**.
- Mỗi ticket một nhánh `feature/KAN-xx-...` từ `develop`; **commit luôn bắt đầu bằng `KAN-xx`**.
- Phiên chính là điều phối: giao việc cho 2 subagent model `sonnet` (FE chỉ sửa `frontend/`, BE chỉ sửa `backend/`), review diff trước khi merge `--no-ff` vào `develop`, rồi push.
- Subagent không gọi Jira, không merge, không push.

Chạy local:

```bash
docker compose up -d --build                         # cả hệ thống bằng 1 lệnh (FE :5173, API :8081, Keycloak :8080, Mailpit :8025)
# hoặc chạy để phát triển:
docker compose -f infra/docker-compose.yml up -d    # PostgreSQL :5432, Keycloak :8080
cd backend && mvn spring-boot:run                    # API :8081, /swagger-ui.html
cd frontend && npm install && npm run dev            # http://localhost:5173
```
