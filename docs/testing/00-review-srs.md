# 00. Review SRS và ghi nhận góp ý

Ticket **KAN-64** (QA), user story US-01.3. Đối tượng review: [04-srs.md](../analysis/04-srs.md) (41 FR, 34 NFR), đối chiếu với [api-contract.md](../api-contract.md), [05-use-case.md](../analysis/05-use-case.md), [06-dac-ta-use-case.md](../analysis/06-dac-ta-use-case.md), [08-ma-tran-quyen.md](../analysis/08-ma-tran-quyen.md) và mã nguồn backend (`@PreAuthorize` của các controller, thông điệp lỗi trong service).

Người review: QA (subagent BE kiêm QA). Ngày: 2026-12-13. Phương pháp: đọc đối chiếu tài liệu với mã nguồn; chưa chạy hệ thống.

## 1. Checklist review

| # | Tiêu chí | Cách kiểm tra | Kết quả | Ghi chú |
|---|---|---|---|---|
| 1 | Đầy đủ: mỗi user story nghiệp vụ (US-03.x đến US-09.x) có ít nhất một FR | Đối chiếu bảng 5.1 với danh sách US trong `jira/backlog-jira-import.csv` | Đạt | 23 US nghiệp vụ đều có FR; US-01.x, US-02.x, US-10.x, US-11.x là US quy trình/kiểm thử/triển khai nên không có FR (đúng) |
| 2 | Đầy đủ: mọi FR xuất hiện trong bảng truy vết 5.1 | Đếm FR-01 đến FR-41 trong bảng 5.1 | Đạt | Không FR nào mồ côi |
| 3 | Đầy đủ: use case UC01 đến UC28 đều có FR tương ứng | Đối chiếu bảng UC trong `05-use-case.md` | Đạt | UC28 ứng FR-41, UC27 ứng FR-40, UC10 ứng FR-16 |
| 4 | Nhất quán mã quyền: cột "Quyền" của FR khớp `@PreAuthorize` | Đối chiếu từng controller (`grep @PreAuthorize`) với cột Quyền | Đạt | 15 mã quyền đều khớp; `GET /api/admin/roles` dùng `hasAnyAuthority('ROLE_MANAGE','USER_MANAGE')` đúng như FR-06 |
| 5 | Nhất quán với API contract (đường dẫn, mã lỗi) | Đọc song song SRS mục 3 và contract | Đạt có góp ý | Xem góp ý G-02, G-05 |
| 6 | Nhất quán với thông điệp lỗi trong mã nguồn | Đối chiếu ví dụ lỗi (NFR-13, FR-33) | Đạt | "Đã gia hạn tối đa 1 lần" là ví dụ minh họa, thông điệp thật do `MyLoanService` sinh ra theo `maxRenewals` |
| 7 | Kiểm thử được: mỗi FR có điều kiện đúng/sai và mã HTTP rõ ràng | Đọc từng FR, đánh dấu FR thiếu tiêu chí | Đạt có góp ý | FR-38 và FR-15 thiếu giới hạn biên (G-01, G-03); đã bổ sung |
| 8 | Kiểm thử được: NFR có chỉ số đo được | Đọc mục 4 | Đạt có góp ý | NFR-09 (dưới 1 giây, 10.000 đầu sách) cần dữ liệu lớn để đo (G-06); NFR-14 (375 px, 1440 px) kiểm tay |
| 9 | Truy vết US → FR → UC → TC | Bảng 5.1, bảng UC, file `02-test-case-tong-hop.md` | Đạt | Truy vết đến TC ở [02-test-case-tong-hop.md](02-test-case-tong-hop.md) |
| 10 | Không mâu thuẫn nội bộ (số liệu, mặc định) | So FR-24 với contract mục 7 | Đạt | Mặc định 14, 5, 10, 5000, 0,5, 1,0, 3, 1 khớp |
| 11 | Nhất quán lịch job | So FR-31, FR-41, NFR-12 với contract mục 8 | Đạt sau sửa | Ghi chú 5.2 cũ lỗi thời sau KAN-134 (G-02) |
| 12 | Phạm vi rõ ràng (trong/ngoài) | Đối chiếu 1.2 với `02-actor-pham-vi.md` | Đạt | |
| 13 | Thuật ngữ thống nhất (đầu sách, bản sao, lượt mượn) | Đọc 1.3 và các FR | Đạt | |
| 14 | Ràng buộc đầu vào có giá trị cụ thể (độ dài, khoảng) | Đọc FR-06, FR-13, FR-18, FR-21 | Đạt | Regex tên vai trò, 2 MB, 5 MB, 1 đến 48 tháng đều nêu rõ |

## 2. Bảng góp ý

Trạng thái: **Đã sửa** (đã sửa trong `04-srs.md` ở commit KAN-64), **Ghi nhận** (đề xuất, chờ nhóm quyết), **Đóng** (không cần sửa).

| Mã | Vị trí | Vấn đề | Đề xuất | Trạng thái |
|---|---|---|---|---|
| G-01 | FR-38 | Chưa nêu giới hạn kỳ báo cáo. Mã nguồn (`ReportService.MAX_DAYS = 366`) trả 400 khi kỳ vượt 366 ngày, khi `from` sau `to`, khi thiếu ngày hoặc `format` khác pdf/xlsx; SRS không ghi nên không viết được tiêu chí kiểm thử từ SRS | Bổ sung các ràng buộc vào FR-38 | Đã sửa |
| G-02 | Mục 5.2 (lưu ý sai khác) | Ghi rằng hợp đồng ghi chung job 07:00 cho cả nhắc hạn và hết hạn đặt trước. Sau commit KAN-134, `api-contract.md` mục 8 đã tách (07:00 nhắc hạn, 00:05 hết hạn đặt trước) nên ghi chú lỗi thời | Sửa ghi chú: không còn sai khác về lịch job | Đã sửa |
| G-03 | FR-15 | Không nêu hành vi `sort` sai và `size` quá lớn. Mã nguồn: trường sắp xếp ngoài `title`, `publishYear`, `createdAt` trả 400; `size` > 100 bị cắt về 100 (`BookService.MAX_PAGE_SIZE`); `size` < 1 trả 400 | Bổ sung vào FR-15 | Đã sửa |
| G-04 | FR-10, NFR-05 | "Thao tác quan trọng" chưa liệt kê đủ mã hành động chuẩn (LOGIN, LOGIN_ERROR, CREATE, UPDATE, DELETE, BORROW, RETURN, PERMISSION_CHANGE, ...) để kiểm tra từng hành động có ghi nhật ký | Đề xuất thêm bảng hành động và đối tượng (`entityType`) vào SRS hoặc `data-dictionary.md`; test case KAN-88 tạm kiểm `PERMISSION_CHANGE` | Ghi nhận |
| G-05 | `api-contract.md` mục 5 (DELETE `/api/books/{id}`) so với FR-12 | Contract chỉ ghi "409 nếu có bản sao đang mượn"; SRS và mã nguồn còn trả 409 khi sách có lịch sử mượn/đặt trước. Test case theo SRS | Cập nhật contract cho khớp SRS (ngoài phạm vi sửa của QA) | Ghi nhận |
| G-06 | NFR-09 | Chỉ tiêu "dưới 1 giây với 10.000 đầu sách" chưa nói đo ở đâu (API hay giao diện), bao nhiêu lần, phân vị nào | Đề xuất: đo ở API `GET /api/books`, 30 lần liên tiếp, phân vị 95 dưới 1 giây, trên dữ liệu sinh thêm 10.000 đầu sách; xem kế hoạch ở [01-test-plan.md](01-test-plan.md) | Ghi nhận |
| G-07 | NFR-04 | Ngưỡng khóa "5 lần, chờ 60 giây, tăng dần đến 15 phút" trùng cấu hình realm (`failureFactor` 5, `waitIncrementSeconds` 60, `maxFailureWaitSeconds` 900) | Không cần sửa; dùng làm cơ sở TC-AUTH khóa tài khoản | Đóng |
| G-08 | FR-03 | Mã thẻ "DG + 6 số" trùng với dữ liệu mẫu DG000001 đến DG000005; hồ sơ tự tạo cho độc giả mới sẽ là DG000006 (dãy `reader_card_seq`) | Dùng trong test case; không cần sửa | Đóng |
| G-09 | FR-24 | Quy định mượn có `holdDays`, `maxRenewals` nhưng SRS không nêu khoảng giá trị hợp lệ; mã nguồn trả 400 khi `loanDays` ≤ 0, `holdDays` ≤ 0, `maxRenewals` < 0 | Đề xuất bổ sung khoảng hợp lệ của 8 tham số vào FR-24 | Ghi nhận |
| G-10 | FR-25, FR-26 | FR-25 liệt kê 4 lý do không đủ điều kiện; FR-26 không nêu thông điệp tổng hợp "Độc giả không đủ điều kiện mượn: ..." | Không cần sửa SRS; thông điệp ghi ở test case KAN-112 | Đóng |
| G-11 | FR-21 | "Hạn thẻ không được ở quá khứ" khi tạo độc giả có trong mã nguồn (`ReaderManagementService`) nhưng SRS không nêu | Đề xuất thêm vào FR-21 | Ghi nhận |
| G-12 | NFR-26 | "Test truy cập trái phép bằng MockMvc `jwt()`" chưa nói độ phủ (mọi endpoint hay một số) | Test case KAN-94 lập ma trận vai trò × endpoint để bao phủ toàn bộ | Đóng (xử lý ở KAN-94) |

## 3. Tổng kết

- Số góp ý: 12. Đã sửa trong SRS: 3 (G-01, G-02, G-03). Ghi nhận chờ nhóm: 5 (G-04, G-05, G-06, G-09, G-11; riêng G-05 là thay đổi contract). Đóng: 4 (G-07, G-08, G-10, G-12).
- Không phát hiện sai mã quyền nào giữa SRS và `@PreAuthorize`.
- Rủi ro kiểm thử còn lại: NFR-09 cần dữ liệu lớn; NFR-14 và NFR-18 cần kiểm thủ công trên nhiều trình duyệt.
