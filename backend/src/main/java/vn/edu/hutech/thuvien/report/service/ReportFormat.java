package vn.edu.hutech.thuvien.report.service;

import java.util.Locale;

import vn.edu.hutech.thuvien.common.exception.BusinessException;

/** Định dạng file báo cáo (?format=pdf|xlsx). */
public enum ReportFormat {
    PDF("application/pdf", "pdf"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx");

    private final String contentType;
    private final String extension;

    ReportFormat(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    /** Rỗng hoặc null = PDF; giá trị khác pdf/xlsx là lỗi 400. */
    public static ReportFormat parse(String value) {
        if (value == null || value.isBlank()) {
            return PDF;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "pdf" -> PDF;
            case "xlsx" -> XLSX;
            default -> throw new BusinessException("Định dạng báo cáo chỉ nhận pdf hoặc xlsx");
        };
    }
}
