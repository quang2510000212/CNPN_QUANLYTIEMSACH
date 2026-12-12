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

import vn.edu.hutech.thuvien.catalog.service.BookImportResult;
import vn.edu.hutech.thuvien.catalog.service.BookImportService;

/** Import/export sách bằng Excel (docs/api-contract.md mục 5); cần BOOK_IMPORT. */
@RestController
@RequestMapping("/api/books")
public class BookExcelController {

    static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final BookImportService importService;

    public BookExcelController(BookImportService importService) {
        this.importService = importService;
    }

    @GetMapping("/import/template")
    @PreAuthorize("hasAuthority('BOOK_IMPORT')")
    public ResponseEntity<byte[]> template() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(XLSX))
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
}
