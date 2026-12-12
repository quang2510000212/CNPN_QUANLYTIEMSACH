package vn.edu.hutech.thuvien.catalog.web;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import vn.edu.hutech.thuvien.catalog.service.BookExportService;
import vn.edu.hutech.thuvien.catalog.service.BookImportResult;
import vn.edu.hutech.thuvien.catalog.service.BookImportService;
import vn.edu.hutech.thuvien.catalog.service.BookSearchCriteria;
import vn.edu.hutech.thuvien.common.excel.ExcelWriter;

/** Import/export sách bằng Excel (docs/api-contract.md mục 5); cần BOOK_IMPORT. */
@RestController
@RequestMapping("/api/books")
public class BookExcelController {

    private final BookImportService importService;
    private final BookExportService exportService;

    public BookExcelController(BookImportService importService, BookExportService exportService) {
        this.importService = importService;
        this.exportService = exportService;
    }

    @GetMapping("/import/template")
    @PreAuthorize("hasAuthority('BOOK_IMPORT')")
    public ResponseEntity<byte[]> template() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ExcelWriter.XLSX_CONTENT_TYPE))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("mau-nhap-sach.xlsx").build().toString())
                .body(importService.template());
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('BOOK_IMPORT')")
    public BookImportResult importBooks(@RequestParam("file") MultipartFile file,
                                        @RequestParam(defaultValue = "false") boolean skipErrors) {
        return importService.importBooks(file, skipErrors);
    }

    /** Cùng bộ lọc với GET /api/books (không phân trang), tối đa 5000 dòng. */
    @GetMapping("/export")
    @PreAuthorize("hasAuthority('BOOK_IMPORT')")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) Integer yearFrom,
            @RequestParam(required = false) Integer yearTo,
            @RequestParam(defaultValue = "false") boolean available) {
        BookSearchCriteria criteria = new BookSearchCriteria(keyword, categoryId, authorId, publisherId,
                yearFrom, yearTo, available);
        return exportService.export(criteria).toResponse();
    }
}
