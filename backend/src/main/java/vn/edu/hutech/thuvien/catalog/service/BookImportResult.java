package vn.edu.hutech.thuvien.catalog.service;

import java.util.List;

/** Kết quả import sách từ Excel: số sách đã ghi, số dòng bị bỏ qua và lỗi từng dòng (row = số dòng trong Excel). */
public record BookImportResult(int imported, int skipped, List<RowError> errors) {

    /** Lỗi của một dòng dữ liệu. */
    public record RowError(int row, String message) {
    }
}
