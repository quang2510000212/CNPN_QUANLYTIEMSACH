# Quy ước làm việc nhóm

## Nhánh

- `main`: bản ổn định, chỉ merge từ `develop` cuối mỗi sprint (kèm tag `v0.<tuần>.0`).
- `develop`: nhánh tích hợp, mọi PR merge vào đây.
- Nhánh làm việc tạo từ `develop`:
  - `feature/KAN-<số>-mo-ta-ngan`
  - `bugfix/KAN-<số>-mo-ta-ngan`
  - `docs/KAN-<số>-mo-ta-ngan`

## Commit

Bắt đầu bằng mã Jira để GitHub for Jira tự liên kết:

```
KAN-15 them API gan quyen cho vai tro
KAN-15 #comment xong API, con thieu test #time 1h 30m
KAN-15 #done
```

Đặt `git config user.email` trùng email tài khoản Jira để smart commit hoạt động.

## Pull request

- Tiêu đề: `KAN-<số> <mô tả>`; điền đủ mẫu PR.
- Ít nhất 1 người review (Tester/QA hoặc người cùng mảng).
- CI phải xanh trước khi merge. Dùng **Squash and merge**.

## Trạng thái trên Jira

To Do → In Progress (khi tạo nhánh) → In Review (khi mở PR) → Done (khi PR được merge và đạt tiêu chí chấp nhận).

Cập nhật trạng thái mỗi ngày; họp ngắn (daily) 15 phút, cuối tuần sprint review + retrospective ghi vào Confluence hoặc `docs/sprint-notes/`.

## Lỗi

Mọi lỗi tìm thấy ghi thành issue loại **Bug** trên Jira: bước tái hiện, kết quả mong đợi, kết quả thực tế, ảnh chụp, mức độ.
