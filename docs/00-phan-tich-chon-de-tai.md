# Phân tích lựa chọn đề tài

## Đề tài đề xuất

**LV23-038 – Ứng dụng website hỗ trợ hệ thống phân quyền vai trò trong thư viện**

| Thuộc tính | Giá trị |
|---|---|
| Lĩnh vực | Thư viện |
| Nền tảng | Website |
| Độ khó | Trung bình |
| Thực thể chính | sách, độc giả, mượn trả, phạt trễ hạn |
| Nghiệp vụ trọng tâm | hệ thống phân quyền vai trò |
| AI/ML mở rộng | gợi ý sách |
| Mã tương đương (cùng nội dung, khác tên) | LV23-018, LV23-058, LV23-078, LV23-098 |

## Cách lọc từ 3.500 đề tài

1. **Nền tảng = Website (700 đề tài).** Hướng dẫn chấm dành 35% cho lập trình và 15% cho CSDL/API. Website chỉ có một giao diện; "Web + Mobile" hay "Web + Desktop" bắt nhóm 5 người làm hai frontend trong 8 tuần, còn Mobile/Desktop khó triển khai demo online cho giảng viên chấm.
2. **Độ khó = Trung bình (còn 210 đề tài).** Thang điểm không cộng thêm cho độ khó, nên chọn mức Trung bình để dồn thời gian vào chất lượng, kiểm thử và tài liệu.
3. **Nghiệp vụ trọng tâm trùng với yêu cầu bắt buộc.** Trong 210 đề tài trên chỉ có 6 loại nghiệp vụ trọng tâm: phản hồi/đánh giá, CSKH, bán hàng–thanh toán, phân quyền vai trò, theo dõi thời gian thực, nhân sự–ca làm. Yêu cầu chung của môn đã bắt buộc mọi nhóm làm "đăng nhập, phân quyền". Chọn **phân quyền vai trò** nghĩa là phần trọng tâm của đề tài cũng chính là phần bắt buộc – không phải làm thêm một khối nghiệp vụ riêng. Các lựa chọn còn lại đều có nhược điểm: thời gian thực cần WebSocket, bán hàng–thanh toán cần cổng thanh toán, CSKH và phản hồi khá mỏng về nghiệp vụ.
4. **Lĩnh vực = Thư viện.** Trong 7 lĩnh vực có đề tài phân quyền vai trò dạng Website–Trung bình (Bảo hiểm, Bất động sản, Du lịch, Gym/yoga, Nhà thuốc, Sửa chữa, Thư viện), thư viện là nghiệp vụ quen thuộc nhất:
   - chỉ 4 thực thể, quy trình mượn – trả – phạt rõ ràng, dễ viết SRS và test case;
   - có sẵn 3 vai trò tự nhiên (Admin, Thủ thư, Độc giả) để thể hiện phân quyền;
   - "phạt trễ hạn" cho sẵn quy tắc nghiệp vụ để viết unit test (tính tiền phạt, kiểm tra điều kiện mượn);
   - gợi ý sách là AI dễ làm nhất trong danh sách (lọc theo nội dung, không cần huấn luyện mô hình);
   - nhiều tài liệu tham khảo, giảng viên dễ hiểu khi chấm.

## Điểm cộng nên làm để lấy điểm cao

- Phân quyền **động**: Admin tạo vai trò và tích chọn quyền trên ma trận, không gán cứng trong code. Đây là điểm khác biệt rõ nhất so với đề tài thư viện thông thường.
- Kiểm tra quyền ở **cả API (403) và giao diện** (ẩn menu/nút), có test tự động chứng minh.
- Nhật ký hoạt động (audit log).
- CI trên GitHub Actions chạy test ở mỗi PR; demo online có sẵn tài khoản cho 3 vai trò.
- Jira có đủ sprint, story points, burndown chart; mọi commit/PR gắn mã Jira.

## Rủi ro và cách giảm

| Rủi ro | Cách giảm |
|---|---|
| Đề tài "Trung bình" có thể bị xem là đơn giản | Làm phân quyền động + audit log + gợi ý sách (AI) để nâng độ sâu; có thể đăng ký tên LV23-098 (có chữ "gợi ý AI") nếu muốn thể hiện phần AI ngay từ tên đề tài |
| Tuần 3–4 khối lượng lớn (42 và 40 story points) | Backend và Frontend làm song song nhờ API contract chốt ở tuần 2; Tester viết test case từ tuần 3 |
| Nhóm khác cũng chọn thư viện | Có thể đổi sang Gym/yoga (LV08-038) hoặc Nhà thuốc (LV03-038) – cùng khung backlog, chỉ đổi thực thể |
