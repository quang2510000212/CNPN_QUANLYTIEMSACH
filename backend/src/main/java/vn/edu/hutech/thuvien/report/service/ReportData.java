package vn.edu.hutech.thuvien.report.service;

import java.util.List;

/**
 * Nội dung báo cáo độc lập với định dạng xuất: tiêu đề, các dòng thông tin (kỳ báo cáo, ngày lập...), bảng và dòng
 * tổng cộng (có thể null). Giá trị ô: String, Number, ExcelWriter.Money, LocalDate, Instant hoặc null.
 * {@code widths} là tỷ lệ độ rộng cột trong PDF (cùng số phần tử với headers).
 */
public record ReportData(
        String title,
        List<String> infoLines,
        List<String> headers,
        float[] widths,
        List<List<Object>> rows,
        List<Object> totalRow) {
}
