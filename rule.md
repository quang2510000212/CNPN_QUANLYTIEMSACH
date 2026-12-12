# rule.md – Quy tắc dùng model và tiết kiệm token

Áp dụng cho mọi phiên Claude làm việc trong repo này. Bổ sung cho `CLAUDE.md` và skill `kan-jira-github-workflow`.

## 1. Phân công model

| Việc | Ai làm | Model |
|---|---|---|
| Lập kế hoạch wave, chọn ticket, viết/chốt `docs/api-contract.md` | Phiên chính (điều phối) | **Opus 5.5** |
| Viết prompt giao việc cho subagent | Phiên chính | **Opus 5.5** |
| Review kết quả subagent (diff, rủi ro, đối chiếu contract), quyết định merge | Phiên chính | **Opus 5.5** |
| Merge, push, chuyển trạng thái Jira, cập nhật `memory.md` | Phiên chính | **Opus 5.5** (thao tác ngắn) |
| Implement code theo plan (BE, FE), viết test | Subagent | **Sonnet 5.5** (`model: "sonnet"`) |
| Tác vụ nhẹ: đọc/tìm nhiều file, sinh dữ liệu mẫu, viết tài liệu (SRS, test case, hướng dẫn), sửa lỗi lint, chạy lint/test/build | Subagent | **Sonnet 5.5** |

- Phiên chính **không tự viết code tính năng**; chỉ sửa nhỏ khi review (vài dòng) hoặc cấu hình hạ tầng ngắn.
- Mỗi wave tối đa **2 subagent chạy song song**: BE (chỉ `backend/`, `infra/` khi được giao) và FE (chỉ `frontend/`). Tài liệu giao cho một trong hai theo wave.
- Subagent không gọi Jira, không merge, không push.

## 2. Tiết kiệm token

1. **Mở phiên mới**: đọc `memory.md` → `rule.md` → `CLAUDE.md`. Không đọc lại toàn bộ code hay lịch sử chat.
2. **Gom ticket** liền nhau thành một lượt giao việc (4–6 sub-task/agent) thay vì gọi agent cho từng ticket.
3. **Prompt subagent** chỉ trỏ tới file cần đọc (contract, file mẫu), không dán nội dung dài vào prompt.
4. **Báo cáo subagent** ngắn: commit, file chính, kết quả kiểm tra thật, điểm lệch contract.
5. **Review có trọng tâm**: không đọc toàn bộ diff; chỉ xem phạm vi file (`git diff --name-only`), các điểm rủi ro subagent tự nêu, phần bảo mật/quyền, và chạy lại lint/test/build FE.
6. Tra mã ticket bằng `docs/jira-ticket-map.md`, không gọi JQL lặp lại.
7. Sau mỗi wave **cập nhật `memory.md`** (đã xong / rủi ro / bước tiếp theo).
