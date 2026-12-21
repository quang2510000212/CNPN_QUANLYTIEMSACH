package vn.edu.hutech.thuvien.loan.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.loan.service.LoanExportService;
import vn.edu.hutech.thuvien.loan.service.MyLoanStatus;

/** Xuất phiếu mượn ra Excel (docs/api-contract.md mục 7): GET /api/loans/export, cần REPORT_VIEW. */
@RestController
@RequestMapping("/api/loans/export")
public class LoanExportController {

    private final LoanExportService service;

    public LoanExportController(LoanExportService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) Long readerId,
            @RequestParam(required = false) MyLoanStatus status,
            @RequestParam(defaultValue = "false") boolean overdue) {
        return service.export(readerId, status, overdue).toResponse();
    }
}
