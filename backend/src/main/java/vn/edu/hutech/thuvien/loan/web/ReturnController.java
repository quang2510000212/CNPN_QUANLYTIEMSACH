package vn.edu.hutech.thuvien.loan.web;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.loan.service.ReturnLookupResponse;
import vn.edu.hutech.thuvien.loan.service.ReturnResponse;
import vn.edu.hutech.thuvien.loan.service.ReturnService;

/** Trả sách (docs/api-contract.md mục 7); cần LOAN_RETURN. */
@RestController
public class ReturnController {

    private final ReturnService service;

    public ReturnController(ReturnService service) {
        this.service = service;
    }

    @GetMapping("/api/loan-items/by-barcode/{barcode}")
    @PreAuthorize("hasAuthority('LOAN_RETURN')")
    public ReturnLookupResponse lookup(@PathVariable String barcode) {
        return service.lookup(barcode);
    }

    @PostMapping("/api/loans/return")
    @PreAuthorize("hasAuthority('LOAN_RETURN')")
    public ReturnResponse returnItems(@Valid @RequestBody ReturnRequest request) {
        return service.returnItems(request.items());
    }
}
