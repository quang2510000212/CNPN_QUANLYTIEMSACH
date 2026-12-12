# Đối chiếu commit ↔ ticket Jira (các commit ghi nhầm mã)

Một số commit đầu tiên mang mã ticket lệch so với Jira (lỗi tra mã của điều phối viên). Lịch sử git đã push nên không viết lại; bảng dưới là đối chiếu chính thức. Mỗi ticket liên quan trên Jira cũng có comment ghi commit thực tế.

| Commit | Mã ghi trong message | Ticket đúng | Nội dung |
|---|---|---|---|
| `e4bcec8` | KAN-53 | KAN-53, KAN-56, KAN-76 | Khởi tạo repo, CONTRIBUTING, CI GitHub Actions, mẫu PR/issue |
| `d1ed212` | KAN-76 | KAN-75, KAN-77 | Docker Compose PostgreSQL + Keycloak, cấu hình realm thu-vien |
| `ea92acf` | KAN-75 | KAN-74 | Khung Spring Boot |
| `df35a41` | KAN-74 | KAN-73 | Khung ReactJS |
| `bbce02b` | KAN-67 | KAN-69 | API contract (docs/api-contract.md) |
| `3099060` | KAN-66 | KAN-67 | Flyway V2 schema, V3 dữ liệu mẫu, entity |
| `51c10d7` | KAN-63 | KAN-65 | ERD (docs/erd.md) |
| `e0e59ba` | KAN-65 | KAN-66 | Data dictionary |

Các commit từ KAN-77 trở đi đúng mã. Từ nay tra mã trong `docs/jira-ticket-map.md` hoặc bằng JQL trước khi commit.
