package vn.edu.hutech.thuvien.reader.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.service.ReaderExportService;

/** Xuất độc giả ra Excel (docs/api-contract.md mục 6): GET /api/readers/export, cần READER_VIEW. */
@RestController
@RequestMapping("/api/readers/export")
public class ReaderExportController {

    private final ReaderExportService service;

    public ReaderExportController(ReaderExportService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('READER_VIEW')")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ReaderType type,
            @RequestParam(required = false) ReaderStatus status) {
        return service.export(keyword, type, status).toResponse();
    }
}
