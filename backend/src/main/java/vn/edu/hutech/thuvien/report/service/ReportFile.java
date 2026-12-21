package vn.edu.hutech.thuvien.report.service;

/** Báo cáo đã tạo: tên file, content-type và nội dung. */
public record ReportFile(String filename, String contentType, byte[] content) {
}
