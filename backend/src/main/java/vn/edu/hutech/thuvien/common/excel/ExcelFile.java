package vn.edu.hutech.thuvien.common.excel;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** File Excel đã tạo kèm tên file gợi ý; {@link #toResponse()} dựng phản hồi tải về. */
public record ExcelFile(String filename, byte[] content) {

    public ResponseEntity<byte[]> toResponse() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ExcelWriter.XLSX_CONTENT_TYPE))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(content);
    }
}
