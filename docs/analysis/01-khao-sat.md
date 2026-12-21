# 01. Biên bản khảo sát nghiệp vụ thư viện

Tài liệu thuộc đề tài **LV23-038 – Website hỗ trợ hệ thống phân quyền vai trò trong thư viện** (ticket KAN-57, user story US-01.2).

> **Lưu ý cho nhóm:** các mục có dấu `[...]` là chỗ nhóm điền thông tin thực tế (tên người được phỏng vấn, ngày giờ, địa điểm, chữ ký). Phần "quy định rút ra" ở mục 5 đã được đối chiếu với giá trị mặc định của hệ thống (bảng `loan_rules`) nên nhóm cần xác nhận lại với thư viện được khảo sát; nếu thư viện thực tế quy định khác, Admin có thể chỉnh trên giao diện `/quan-tri/vai-tro` mà không cần sửa mã nguồn.

## 1. Thông tin chung

| Mục | Nội dung |
|---|---|
| Đề tài | LV23-038 – Ứng dụng website hỗ trợ hệ thống phân quyền vai trò trong thư viện |
| Mục đích khảo sát | Xác định actor, quy trình mượn – trả – phạt và các quy định nghiệp vụ cần tin học hóa |
| Đơn vị khảo sát | Thư viện [tên trường/đơn vị] |
| Thời gian | [ngày/tháng/năm], từ [giờ] đến [giờ] |
| Địa điểm | [địa chỉ phòng thư viện] |
| Người thực hiện | [họ tên thành viên nhóm phụ trách BA] |
| Người được phỏng vấn | [họ tên, chức vụ – ví dụ thủ thư phụ trách quầy mượn trả] |
| Người tham dự khác | [nếu có] |

## 2. Bối cảnh thư viện trường

Thư viện trường đại học phục vụ hai nhóm độc giả chính là **sinh viên** và **giảng viên**. Kho sách gồm nhiều đầu sách (mỗi đầu sách có ISBN, tên, tác giả, thể loại, nhà xuất bản, năm xuất bản) và mỗi đầu sách có một hoặc nhiều **bản sao** vật lý, mỗi bản sao có mã vạch và vị trí kệ riêng. Nhân sự gồm thủ thư (làm việc ở quầy mượn trả, nhập sách, quản lý thẻ) và người quản trị hệ thống (cấp tài khoản, cấu hình quy định). Độc giả có thẻ thư viện với mã thẻ và hạn thẻ.

## 3. Phương pháp khảo sát

| Phương pháp | Nội dung thực hiện | Kết quả |
|---|---|---|
| Phỏng vấn thủ thư | Hỏi theo bộ câu hỏi ở mục 7: quy trình mượn, trả, phạt, đặt trước, các tình huống ngoại lệ | Ghi chú phỏng vấn của [người ghi biên bản] |
| Quan sát quy trình | Quan sát thủ thư làm việc tại quầy trong [số] buổi, ghi thời gian xử lý một lượt mượn/trả và các thao tác thủ công | Danh sách vấn đề ở mục 4 |
| Tham khảo nội quy | Đọc nội quy/quy chế mượn trả của thư viện [tên đơn vị] và nội quy thư viện một số trường đại học | Các quy định ở mục 5 |

## 4. Hiện trạng và vấn đề

Quy trình hiện tại ghi nhận (phần lớn thủ công, dùng sổ sách hoặc bảng tính):

1. Độc giả tìm sách bằng cách tra thẻ mục lục giấy hoặc hỏi trực tiếp thủ thư.
2. Thủ thư kiểm tra thẻ, đếm số sách đang mượn bằng sổ theo dõi, ghi phiếu mượn và hẹn ngày trả.
3. Khi trả sách, thủ thư đối chiếu phiếu, tự tính ngày trễ và tiền phạt, thu tiền mặt, viết biên nhận tay.
4. Nhắc hạn trả bằng cách gọi điện hoặc nhắn tin thủ công.

| Mã | Vấn đề | Hậu quả |
|---|---|---|
| VD-01 | Độc giả không biết sách còn hay hết trước khi đến thư viện | Mất thời gian đi lại, không đặt được sách đang cho mượn |
| VD-02 | Kiểm tra điều kiện mượn (thẻ hết hạn, số sách, nợ phạt) làm bằng tay | Dễ sót, cho mượn sai quy định |
| VD-03 | Tính tiền phạt thủ công, mỗi thủ thư tính một kiểu | Sai lệch số tiền, tranh cãi với độc giả |
| VD-04 | Không có hàng đợi đặt trước chính thức | Sách trả về bị người khác mượn trước người đã hẹn |
| VD-05 | Gia hạn phải đến trực tiếp thư viện | Độc giả bỏ qua hạn trả và bị phạt |
| VD-06 | Nhắc hạn không đều | Tăng số sách quá hạn |
| VD-07 | Mọi thủ thư dùng chung một sổ/tài khoản, không rõ ai làm gì | Không truy vết được khi sai sót; không phân tách quyền giữa thủ thư, quản trị và độc giả |
| VD-08 | Thống kê (lượt mượn theo tháng, sách mượn nhiều, tiền phạt) làm cuối kỳ bằng tay | Tốn công, số liệu chậm |

## 5. Quy định mượn – trả rút ra

Các giá trị dưới đây khớp với dữ liệu mặc định của bảng `loan_rules` (migration `V2__domain_schema.sql`) và với `docs/api-contract.md` mục 7 (`LoanRules`). Admin có thể thay đổi bằng `PUT /api/loan-rules` (quyền `ROLE_MANAGE`).

| Quy định | Giá trị mặc định | Trường cấu hình | Ghi chú |
|---|---|---|---|
| Thời hạn mượn | 14 ngày | `loanDays` | Hạn trả = ngày mượn + 14 ngày |
| Số sách tối đa – sinh viên | 5 cuốn | `maxBooksStudent` | Tính trên số cuốn đang mượn |
| Số sách tối đa – giảng viên | 10 cuốn | `maxBooksLecturer` | |
| Phạt trả trễ | 5.000 VND/ngày/cuốn | `finePerDay` | Phạt = số ngày trễ × mức phạt/ngày |
| Phạt hư hỏng | 50% giá sách | `damageFineRate` = 0,5 | Phạt = giá sách × tỷ lệ |
| Phạt mất sách | 100% giá sách | `lostFineRate` = 1,0 | |
| Thời gian giữ sách đặt trước | 3 ngày | `holdDays` | Hết hạn mà chưa đến mượn thì tự hủy |
| Số lần gia hạn tối đa | 1 lần | `maxRenewals` | Mỗi lần cộng thêm `loanDays` ngày |

Điều kiện được mượn: thẻ còn hạn, thẻ không bị khóa, chưa vượt số sách tối đa theo loại độc giả, không còn khoản phạt chưa đóng.

Điều kiện được gia hạn: sách chưa quá hạn, chưa hết số lần gia hạn, không có người đang chờ đặt trước cuốn sách đó.

Đặt trước: chỉ đặt được khi **không còn bản sao sẵn sàng**; hàng đợi theo thứ tự thời gian đặt; khi có sách trả về, bản sao được giữ cho người đứng đầu hàng đợi trong `holdDays` ngày.

## 6. Yêu cầu thu thập được

| Mã | Yêu cầu | Nguồn | Người đề xuất |
|---|---|---|---|
| YC-01 | Tra cứu sách theo tên, tác giả, ISBN và xem còn bản sẵn sàng hay không, không cần đăng nhập | VD-01 | [điền] |
| YC-02 | Hệ thống tự kiểm tra điều kiện mượn khi lập phiếu | VD-02 | [điền] |
| YC-03 | Tự tính tiền phạt trễ hạn, hư hỏng, mất sách; thu tiền và in biên nhận | VD-03 | [điền] |
| YC-04 | Đặt trước có hàng đợi, giữ sách có thời hạn | VD-04 | [điền] |
| YC-05 | Độc giả tự gia hạn trực tuyến | VD-05 | [điền] |
| YC-06 | Nhắc hạn trả qua email và thông báo trong ứng dụng | VD-06 | [điền] |
| YC-07 | Phân quyền theo vai trò (Admin, Thủ thư, Độc giả), Admin tự cấu hình quyền; ghi nhật ký thao tác | VD-07 | [điền] |
| YC-08 | Dashboard và báo cáo PDF/Excel theo kỳ | VD-08 | [điền] |
| YC-09 | Quản lý sách, bản sao, độc giả, import/export Excel để nhập liệu hàng loạt | Quan sát nhập liệu | [điền] |

## 7. Bộ câu hỏi phỏng vấn gợi ý

1. Một lượt mượn sách diễn ra qua những bước nào? Thủ thư kiểm tra những gì trước khi cho mượn?
2. Sinh viên và giảng viên được mượn tối đa bao nhiêu cuốn, trong bao lâu?
3. Tiền phạt tính như thế nào khi trả trễ, làm hỏng hoặc làm mất sách? Ai thu tiền, có biên nhận không?
4. Khi sách đang được mượn hết, độc giả có được đặt trước không? Giữ sách cho người đặt bao lâu?
5. Độc giả có được gia hạn không? Tối đa mấy lần? Khi nào không cho gia hạn?
6. Hiện nay nhắc hạn trả bằng cách nào? Mỗi tháng có khoảng bao nhiêu sách quá hạn?
7. Ai được phép sửa danh mục sách, xóa dữ liệu, thay đổi quy định? Có phân công theo chức danh không?
8. Thư viện cần những báo cáo nào, định kỳ ra sao?

## 8. Xác nhận biên bản

| | Đại diện thư viện | Đại diện nhóm thực hiện |
|---|---|---|
| Họ tên | [điền] | [điền] |
| Chức vụ | [điền] | [điền] |
| Ngày | [điền] | [điền] |
| Chữ ký | | |
