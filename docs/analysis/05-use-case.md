# 05. Sơ đồ use case tổng quát và phân rã

Ticket KAN-62, user story US-01.3.

> **Ghi chú về ký hiệu:** Mermaid không có sơ đồ use case chuẩn UML. Các sơ đồ dưới đây dùng `flowchart LR`, trong đó **actor là hình chữ nhật**, **use case là hình viên thuốc (gần giống ellipse)** và ranh giới hệ thống là `subgraph`. Mũi tên liền nối actor với use case; mũi tên đứt nét thể hiện quan hệ `include` hoặc `extend`. Mã UCxx dùng chung với [06-dac-ta-use-case.md](06-dac-ta-use-case.md); cột "Đặc tả" đánh dấu UC có đặc tả chi tiết.

## 1. Danh sách use case

| Mã | Use case | Actor chính | Quyền | Module | Đặc tả |
|---|---|---|---|---|---|
| UC01 | Đăng nhập / đăng xuất | Mọi người dùng | — | Xác thực | có |
| UC02 | Đăng ký tài khoản, quên mật khẩu | Khách | — | Xác thực | |
| UC03 | Xem thông tin và quyền của tôi | Người đăng nhập | — | Xác thực | |
| UC04 | Quản lý vai trò | Admin | `ROLE_MANAGE` | Xác thực | có |
| UC05 | Quản lý ma trận quyền | Admin | `ROLE_MANAGE` | Xác thực | có |
| UC06 | Cấu hình quy định mượn | Admin | `ROLE_MANAGE` | Xác thực | |
| UC07 | Quản lý người dùng | Admin | `USER_MANAGE` | Xác thực | có |
| UC08 | Xem nhật ký hoạt động | Admin | `AUDIT_VIEW` | Xác thực | |
| UC09 | Tra cứu sách | Khách, Độc giả | công khai | Danh mục và sách | có |
| UC10 | Xem chi tiết và sách tương tự | Khách, Độc giả | công khai | Danh mục và sách | |
| UC11 | Xem sách gợi ý | Độc giả | đăng nhập | Danh mục và sách | |
| UC12 | Quản lý thể loại, tác giả, NXB | Thủ thư | `BOOK_MANAGE` | Danh mục và sách | |
| UC13 | Quản lý đầu sách | Thủ thư | `BOOK_MANAGE` | Danh mục và sách | có |
| UC14 | Quản lý bản sao | Thủ thư | `BOOK_MANAGE` | Danh mục và sách | |
| UC15 | Import sách từ Excel | Thủ thư | `BOOK_IMPORT` | Danh mục và sách | có |
| UC16 | Export sách ra Excel | Thủ thư | `BOOK_IMPORT` | Danh mục và sách | |
| UC17 | Quản lý hồ sơ độc giả và thẻ | Thủ thư | `READER_VIEW`, `READER_MANAGE` | Độc giả | |
| UC18 | Cập nhật hồ sơ cá nhân | Độc giả | đăng nhập | Độc giả | |
| UC19 | Lập phiếu mượn | Thủ thư | `LOAN_CREATE` | Mượn trả | có |
| UC20 | Trả sách và tính phạt | Thủ thư | `LOAN_RETURN` | Mượn trả | có |
| UC21 | Đặt trước sách | Độc giả | `RESERVATION_OWN` | Mượn trả | có |
| UC22 | Gia hạn sách | Độc giả | `LOAN_RENEW_OWN` | Mượn trả | có |
| UC23 | Xem sách đang mượn, lịch sử và phạt | Độc giả | `LOAN_VIEW_OWN` | Mượn trả | |
| UC24 | Thu tiền phạt, in biên nhận | Thủ thư | `FINE_MANAGE` | Mượn trả | có |
| UC25 | Xem dashboard | Thủ thư, Admin | `REPORT_VIEW` | Báo cáo và thông báo | |
| UC26 | Xuất báo cáo PDF/Excel | Thủ thư, Admin | `REPORT_VIEW` | Báo cáo và thông báo | có |
| UC27 | Xem và đọc thông báo | Người đăng nhập | — | Báo cáo và thông báo | |
| UC28 | Nhắc hạn trả sách tự động | Bộ lập lịch | — | Báo cáo và thông báo | |

## 2. Sơ đồ tổng quát

```mermaid
flowchart LR
    K["Khách"]
    DG["Độc giả"]
    TT["Thủ thư"]
    AD["Admin"]
    KC["Keycloak"]
    SMTP["Email SMTP"]
    SCH["Bộ lập lịch"]

    subgraph HT["Hệ thống Thư viện RBAC"]
        M1(["Xác thực và phân quyền"])
        M2(["Danh mục và sách"])
        M3(["Độc giả"])
        M4(["Mượn trả"])
        M5(["Báo cáo và thông báo"])
    end

    K --- M2
    K --- M1
    DG --- M1
    DG --- M2
    DG --- M3
    DG --- M4
    DG --- M5
    TT --- M2
    TT --- M3
    TT --- M4
    TT --- M5
    AD --- M1
    AD --- M5
    AD -.->|"kế thừa quyền thủ thư"| TT
    M1 --- KC
    M5 --- SMTP
    SCH --- M5
    SCH --- M4
```

Admin có toàn bộ quyền của thủ thư và các quyền dành cho độc giả (`LOAN_VIEW_OWN`, `LOAN_RENEW_OWN`, `RESERVATION_OWN`), nên được vẽ là kế thừa; quan hệ này do ma trận quyền trong V1 quyết định, không phải kế thừa vai trò trong mã.

## 3. Module Xác thực và phân quyền

```mermaid
flowchart LR
    K["Khách"]
    U["Người dùng đã đăng nhập"]
    AD["Admin"]
    KC["Keycloak"]
    subgraph SYS["Xác thực và phân quyền"]
        UC01(["UC01 Đăng nhập, đăng xuất"])
        UC02(["UC02 Đăng ký, quên mật khẩu"])
        UC03(["UC03 Xem thông tin và quyền của tôi"])
        UC04(["UC04 Quản lý vai trò"])
        UC05(["UC05 Quản lý ma trận quyền"])
        UC06(["UC06 Cấu hình quy định mượn"])
        UC07(["UC07 Quản lý người dùng"])
        UC08(["UC08 Xem nhật ký hoạt động"])
        U07a(["Khóa, mở khóa tài khoản"])
        U07b(["Gán vai trò"])
        U07c(["Đặt lại mật khẩu"])
    end
    K --- UC01
    K --- UC02
    U --- UC03
    AD --- UC04
    AD --- UC05
    AD --- UC06
    AD --- UC07
    AD --- UC08
    UC07 -.->|"include"| U07a
    UC07 -.->|"include"| U07b
    UC07 -.->|"include"| U07c
    UC01 --- KC
    UC02 --- KC
    UC04 --- KC
    UC07 --- KC
    UC05 -.->|"extend: ghi nhật ký PERMISSION_CHANGE"| UC08
```

## 4. Module Danh mục và sách

```mermaid
flowchart LR
    K["Khách"]
    DG["Độc giả"]
    TT["Thủ thư"]
    subgraph SYS["Danh mục và sách"]
        UC09(["UC09 Tra cứu sách"])
        UC10(["UC10 Xem chi tiết, sách tương tự"])
        UC11(["UC11 Xem sách gợi ý"])
        UC12(["UC12 Quản lý thể loại, tác giả, NXB"])
        UC13(["UC13 Quản lý đầu sách"])
        UC14(["UC14 Quản lý bản sao"])
        UC15(["UC15 Import sách từ Excel"])
        UC16(["UC16 Export sách ra Excel"])
        RSV(["Đặt trước sách UC21"])
        COVER(["Tải ảnh bìa"])
        TPL(["Tải file mẫu Excel"])
    end
    K --- UC09
    K --- UC10
    DG --- UC09
    DG --- UC10
    DG --- UC11
    TT --- UC12
    TT --- UC13
    TT --- UC14
    TT --- UC15
    TT --- UC16
    UC10 -.->|"extend"| UC09
    UC10 -.->|"extend: đặt trước UC21, cần đăng nhập"| RSV
    UC13 -.->|"include"| UC12
    UC13 -.->|"extend"| COVER
    UC13 -.->|"include"| UC14
    UC15 -.->|"include"| TPL
```

## 5. Module Độc giả

```mermaid
flowchart LR
    DG["Độc giả"]
    TT["Thủ thư"]
    subgraph SYS["Độc giả"]
        UC17(["UC17 Quản lý hồ sơ độc giả và thẻ"])
        R1(["Thêm, sửa độc giả"])
        R2(["Gia hạn thẻ"])
        R3(["Khóa, mở khóa thẻ"])
        R4(["Export danh sách độc giả"])
        UC18(["UC18 Cập nhật hồ sơ cá nhân"])
        UC23(["UC23 Xem sách đang mượn, lịch sử, phạt"])
    end
    TT --- UC17
    UC17 -.->|"include"| R1
    UC17 -.->|"include"| R2
    UC17 -.->|"include"| R3
    UC17 -.->|"extend"| R4
    DG --- UC18
    DG --- UC23
```

## 6. Module Mượn trả

```mermaid
flowchart LR
    DG["Độc giả"]
    TT["Thủ thư"]
    SCH["Bộ lập lịch"]
    subgraph SYS["Mượn trả"]
        UC19(["UC19 Lập phiếu mượn"])
        CHK(["Kiểm tra điều kiện mượn"])
        UC20(["UC20 Trả sách và tính phạt"])
        FIN(["Tính phạt trễ, hư hỏng, mất"])
        Q(["Chuyển sách cho người đặt trước"])
        UC21(["UC21 Đặt trước sách"])
        UC22(["UC22 Gia hạn sách"])
        CHKR(["Kiểm tra quá hạn, số lần, người đặt trước"])
        UC23(["UC23 Xem sách đang mượn, lịch sử, phạt"])
        UC24(["UC24 Thu tiền phạt, in biên nhận"])
        LST(["Xem danh sách phiếu mượn, đặt trước"])
        EXP(["Hủy đặt trước hết hạn giữ"])
    end
    TT --- UC19
    TT --- UC20
    TT --- UC24
    TT --- LST
    DG --- UC21
    DG --- UC22
    DG --- UC23
    UC19 -.->|"include"| CHK
    UC20 -.->|"include"| FIN
    UC20 -.->|"extend: có người đặt trước"| Q
    UC22 -.->|"include"| CHKR
    UC24 -.->|"include"| FIN
    SCH --- EXP
    EXP -.->|"extend"| Q
```

## 7. Module Báo cáo và thông báo

```mermaid
flowchart LR
    TT["Thủ thư"]
    AD["Admin"]
    DG["Độc giả"]
    SCH["Bộ lập lịch"]
    SMTP["Email SMTP"]
    subgraph SYS["Báo cáo và thông báo"]
        UC25(["UC25 Xem dashboard"])
        UC26(["UC26 Xuất báo cáo PDF, Excel"])
        EXL(["Export phiếu mượn Excel"])
        UC27(["UC27 Xem và đọc thông báo"])
        UC28(["UC28 Nhắc hạn trả sách tự động"])
        MAIL(["Gửi email nhắc hạn"])
    end
    TT --- UC25
    AD --- UC25
    TT --- UC26
    AD --- UC26
    TT --- EXL
    DG --- UC27
    TT --- UC27
    SCH --- UC28
    UC28 -.->|"include"| MAIL
    UC28 -.->|"include: tạo thông báo"| UC27
    MAIL --- SMTP
    UC26 -.->|"extend"| UC25
```
