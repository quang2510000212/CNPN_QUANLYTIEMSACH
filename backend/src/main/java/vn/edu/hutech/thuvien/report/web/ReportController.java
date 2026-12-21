package vn.edu.hutech.thuvien.report.web;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.report.service.ReportFile;
import vn.edu.hutech.thuvien.report.service.ReportFormat;
import vn.edu.hutech.thuvien.report.service.ReportService;

/** Báo cáo xuất PDF/Excel (docs/api-contract.md mục 9); cần REPORT_VIEW. */
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAuthority('REPORT_VIEW')")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/loans")
    public ResponseEntity<byte[]> loans(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "pdf") String format) {
        return respond(service.loans(from, to, ReportFormat.parse(format)));
    }

    @GetMapping("/overdue")
    public ResponseEntity<byte[]> overdue(@RequestParam(defaultValue = "pdf") String format) {
        return respond(service.overdue(ReportFormat.parse(format)));
    }

    @GetMapping("/fines")
    public ResponseEntity<byte[]> fines(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "pdf") String format) {
        return respond(service.fines(from, to, ReportFormat.parse(format)));
    }

    private static ResponseEntity<byte[]> respond(ReportFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.filename()).build().toString())
                .body(file.content());
    }
}
