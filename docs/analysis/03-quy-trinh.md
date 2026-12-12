# 03. Sơ đồ quy trình mượn – trả – phạt

Ticket KAN-59, user story US-01.3. Sơ đồ dùng Mermaid `flowchart TD`, mỗi làn bơi (swimlane) là một `subgraph`. Mỗi quy trình bám theo mã cài đặt (`LoanService`, `ReturnService`, `ReservationService`, `ReservationQueueService`, `ReservationExpiryService`, `MyLoanService`, `FineService`) và `docs/api-contract.md` mục 7.

## 1. Lập phiếu mượn

Màn hình `/muon-tra/muon`, quyền `LOAN_CREATE`. API: `GET /api/loans/check?cardNumber=` rồi `POST /api/loans`.

```mermaid
flowchart TD
    subgraph TT["Thủ thư"]
        A1(["Bắt đầu"]) --> A2["Nhập mã thẻ độc giả"]
        A5["Nhập hoặc quét mã vạch các bản sao"] --> A6["Xác nhận lập phiếu"]
        A9["Giao sách cho độc giả"] --> A10(["Kết thúc"])
        X1["Thông báo lý do, không lập phiếu"] --> A10
    end
    subgraph HT["Hệ thống"]
        A2 --> B1{"Tìm thấy độc giả theo mã thẻ"}
        B1 -- "Không" --> X0["Lỗi 404: Không tìm thấy độc giả với mã thẻ này"]
        X0 --> A10
        B1 -- "Có" --> B2{"Thẻ còn hạn, không bị khóa,<br/>chưa đủ số sách tối đa,<br/>không nợ phạt"}
        B2 -- "Không" --> X1
        B2 -- "Có" --> A5
        A6 --> B3{"Bản sao có tồn tại,<br/>trạng thái AVAILABLE<br/>hoặc READY của đúng người đặt,<br/>và tổng số sách không vượt mức"}
        B3 -- "Không" --> X2["Lỗi 400 kèm lý do"]
        X2 --> A5
        B3 -- "Có" --> B4["Tạo Loan và LoanItem,<br/>hạn trả = hôm nay + loanDays"]
        B4 --> B5["Bản sao chuyển BORROWED,<br/>đặt trước READY chuyển FULFILLED"]
        B5 --> B6["Ghi nhật ký BORROW"]
        B6 --> A9
    end
```

Quy tắc kiểm tra điều kiện (`GET /api/loans/check`): thẻ bị khóa, thẻ hết hạn, đã đạt số sách tối đa (5 sinh viên, 10 giảng viên mặc định), còn khoản phạt chưa đóng.

## 2. Trả sách, tính phạt, chuyển cho người đặt trước

Màn hình `/muon-tra/tra`, quyền `LOAN_RETURN`. API: `GET /api/loan-items/by-barcode/{barcode}` rồi `POST /api/loans/return`.

```mermaid
flowchart TD
    subgraph TT["Thủ thư"]
        A1(["Bắt đầu"]) --> A2["Quét mã vạch bản sao"]
        A4["Xem số ngày trễ và phạt dự kiến,<br/>chọn tình trạng GOOD, DAMAGED hoặc LOST"] --> A5["Xác nhận trả"]
        A9["Thông báo khoản phạt cho độc giả"] --> A10(["Kết thúc"])
        X0["Báo không có lượt mượn đang mở"] --> A10
    end
    subgraph HT["Hệ thống"]
        A2 --> B1{"Có lượt mượn đang mở<br/>cho mã vạch"}
        B1 -- "Không" --> X0
        B1 -- "Có" --> A4
        A5 --> B2["Ghi returnedAt và tình trạng"]
        B2 --> B3{"Quá hạn"}
        B3 -- "Có" --> B4["Tạo phạt OVERDUE =<br/>số ngày trễ x finePerDay"]
        B3 -- "Không" --> B5
        B4 --> B5{"Tình trạng khi trả"}
        B5 -- "DAMAGED" --> B6["Tạo thêm phạt DAMAGED =<br/>giá sách x damageFineRate,<br/>bản sao chuyển DAMAGED"]
        B5 -- "LOST" --> B7["Tạo thêm phạt LOST =<br/>giá sách x lostFineRate,<br/>bản sao chuyển LOST"]
        B5 -- "GOOD" --> B9{"Có đặt trước WAITING<br/>cho sách này"}
        B9 -- "Có" --> C1["Bản sao chuyển RESERVED,<br/>đặt trước đầu hàng đợi chuyển READY,<br/>holdUntil = hôm nay + holdDays"]
        B9 -- "Không" --> C2["Bản sao chuyển AVAILABLE"]
        C1 --> D1["Gửi thông báo RESERVATION_READY"]
        D1 --> D2["Ghi nhật ký RETURN"]
        C2 --> D2
        B6 --> D2
        B7 --> D2
        D2 --> A9
    end
```

Ghi chú: chỉ bản sao trả về tình trạng `GOOD` mới quay lại kho (hoặc chuyển cho người đặt trước). Bản sao `DAMAGED` hoặc `LOST` giữ nguyên trạng thái đó cho đến khi thủ thư xử lý ở màn hình quản lý bản sao. Phạt trễ hạn (`OVERDUE`) cộng thêm vào phạt hư hỏng/mất nếu trả sau hạn. Số tiền được làm tròn VND.

## 3. Đặt trước và hết hạn giữ sách

Độc giả đặt ở trang chi tiết sách hoặc `/ca-nhan` (quyền `RESERVATION_OWN`). Trạng thái đặt trước: `WAITING`, `READY`, `FULFILLED`, `CANCELLED`, `EXPIRED`.

```mermaid
flowchart TD
    subgraph DG["Độc giả"]
        A1(["Bắt đầu"]) --> A2["Chọn đặt trước sách"]
        A7["Đến thư viện nhận sách<br/>trong thời hạn giữ"] 
        A8["Hủy đặt trước"]
    end
    subgraph HT["Hệ thống"]
        A2 --> B1{"Còn bản sao sẵn sàng"}
        B1 -- "Có" --> X1["Lỗi 400: Sách vẫn còn bản sẵn sàng,<br/>bạn có thể đến thư viện mượn trực tiếp"]
        B1 -- "Không" --> B2{"Đã đặt hoặc đang mượn<br/>chính sách này"}
        B2 -- "Có" --> X2["Lỗi 400: Bạn đã đặt trước sách này<br/>hoặc Bạn đang mượn sách này"]
        B2 -- "Không" --> B3["Tạo đặt trước WAITING,<br/>xếp cuối hàng đợi"]
        B3 --> B4["Chờ có bản sao được trả"]
        B4 --> B5["Bản sao trả về: đặt trước đầu hàng đợi<br/>chuyển READY, holdUntil = + holdDays"]
        B5 --> B6["Gửi thông báo RESERVATION_READY"]
        B6 --> A7
        A7 --> B7["Thủ thư lập phiếu mượn:<br/>đặt trước chuyển FULFILLED"]
        B5 --> J1{"Quá holdUntil mà chưa mượn"}
        J1 -- "Có" --> J2["Bộ lập lịch 00:05: đặt trước chuyển EXPIRED,<br/>bản sao nhả cho người kế tiếp hoặc AVAILABLE"]
        A8 --> B8{"Đặt trước còn hiệu lực<br/>WAITING hoặc READY"}
        B8 -- "Có" --> B9["Chuyển CANCELLED,<br/>nhả bản sao nếu đang giữ"]
        B8 -- "Không" --> X3["Lỗi 400: Đặt trước này không còn hiệu lực<br/>nên không thể hủy"]
    end
```

## 4. Gia hạn

Độc giả gia hạn ở `/ca-nhan`, quyền `LOAN_RENEW_OWN`. API: `POST /api/me/loans/{loanItemId}/renew`.

```mermaid
flowchart TD
    subgraph DG["Độc giả"]
        A1(["Bắt đầu"]) --> A2["Chọn Gia hạn cho một cuốn đang mượn"]
        A9["Thấy hạn trả mới"] --> A10(["Kết thúc"])
        X9["Thấy lý do không gia hạn được"] --> A10
    end
    subgraph HT["Hệ thống"]
        A2 --> B1{"Lượt mượn là của mình"}
        B1 -- "Không" --> X0["Lỗi 404: Không tìm thấy lượt mượn"]
        X0 --> A10
        B1 -- "Có" --> B2{"Sách chưa được trả"}
        B2 -- "Không" --> X1["Lỗi 400: Sách đã được trả,<br/>không thể gia hạn"]
        B2 -- "Có" --> B3{"Chưa quá hạn"}
        B3 -- "Không" --> X2["Lỗi 400: Sách đã quá hạn,<br/>không thể gia hạn"]
        B3 -- "Có" --> B4{"renewCount nhỏ hơn maxRenewals"}
        B4 -- "Không" --> X3["Lỗi 400: Đã gia hạn tối đa N lần"]
        B4 -- "Có" --> B5{"Có người đặt trước WAITING"}
        B5 -- "Có" --> X4["Lỗi 400: Có người đặt trước sách này<br/>nên không thể gia hạn"]
        B5 -- "Không" --> B6["dueDate = dueDate + loanDays,<br/>renewCount tăng 1, ghi nhật ký RENEW"]
        B6 --> A9
        X1 --> X9
        X2 --> X9
        X3 --> X9
        X4 --> X9
    end
```

## 5. Thu tiền phạt

Màn hình `/phat`, quyền `FINE_MANAGE`. API: `GET /api/fines`, `POST /api/fines/{id}/pay`, `GET /api/fines/{id}/receipt`.

```mermaid
flowchart TD
    subgraph DG["Độc giả"]
        A1(["Bắt đầu"]) --> A2["Đến quầy nộp tiền phạt"]
        A8["Nhận biên nhận"] --> A9(["Kết thúc"])
    end
    subgraph TT["Thủ thư"]
        A2 --> T1["Lọc khoản phạt UNPAID<br/>của độc giả"]
        T1 --> T2["Thu tiền mặt, bấm Ghi nhận đã thu"]
        T4["Tải biên nhận PDF, in đưa độc giả"] --> A8
    end
    subgraph HT["Hệ thống"]
        T2 --> B1{"Khoản phạt đang UNPAID"}
        B1 -- "Không" --> X1["Lỗi 409: Khoản phạt này đã được thu tiền"]
        B1 -- "Có" --> B2["Chuyển PAID, ghi paidAt và collectedBy,<br/>ghi nhật ký"]
        B2 --> B3["Độc giả hết nợ phạt<br/>nếu không còn khoản UNPAID khác"]
        B2 --> T4
    end
```

Biên nhận chỉ tạo được khi khoản phạt đã `PAID`; nếu chưa, API trả 400 với thông báo "Khoản phạt chưa được thu tiền nên chưa có biên nhận".
