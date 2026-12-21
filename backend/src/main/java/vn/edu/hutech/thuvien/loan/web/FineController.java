package vn.edu.hutech.thuvien.loan.web;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.service.FineResponse;
import vn.edu.hutech.thuvien.loan.service.FineService;

/** Quản lý khoản phạt (docs/api-contract.md mục 7); cần FINE_MANAGE. */
@RestController
@RequestMapping("/api/fines")
public class FineController {

    private final FineService service;

    public FineController(FineService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FINE_MANAGE')")
    public PageResponse<FineResponse> list(
            @RequestParam(required = false) FineStatus status,
            @RequestParam(required = false) Long readerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(status, readerId, page, size);
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('FINE_MANAGE')")
    public FineResponse pay(@PathVariable Long id, Authentication auth) {
        return service.pay(id, auth.getName());
    }

    @GetMapping("/{id}/receipt")
    @PreAuthorize("hasAuthority('FINE_MANAGE')")
    public ResponseEntity<byte[]> receipt(@PathVariable Long id) {
        FineService.Receipt receipt = service.receipt(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(receipt.filename()).build().toString())
                .body(receipt.content());
    }
}
